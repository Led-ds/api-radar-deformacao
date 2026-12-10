package com.ass.br.apiradar.evidence.infrastructure.pdf;

import com.ass.br.apiradar.evidence.domain.model.ComparisonClassification;
import com.ass.br.apiradar.evidence.domain.model.ComparisonReason;
import com.ass.br.apiradar.evidence.domain.model.ComparisonReasonCategory;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidence;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidenceComparisonAssessment;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidenceComparisonSheet;
import com.ass.br.apiradar.evidence.domain.model.PublishedEvidenceObservation;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Gerador nativo de PDF 1.4 (sem dependências externas) para fichas comparativas
 * lado a lado baseadas exclusivamente no veredito e motivos calculados pelo backend.
 */
@Component
public class PublishedEvidencePdfGenerator {

    private static final float PAGE_WIDTH = 842.0f;
    private static final float PAGE_HEIGHT = 595.0f;
    private static final float MARGIN_X = 28.0f;
    private static final float COLUMN_GAP = 16.0f;
    private static final float FULL_WIDTH = PAGE_WIDTH - (2.0f * MARGIN_X);
    private static final float COLUMN_WIDTH = (FULL_WIDTH - COLUMN_GAP) / 2.0f; // 385 pt
    private static final float FOOTER_SAFE_Y = 34.0f;

    private static final Pattern VALUE_WITH_TRAILING_QUALIFIER = Pattern.compile(
            "^((?:aproximadamente\\s+|cerca\\s+de\\s+)?[+\\-\\u2212]?\\d+(?:[.,]\\d+)?)\\s+(para\\s+(?:baixo|cima).*|\\(.*\\))$",
            Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
    );

    private static final Charset WIN_ANSI = Charset.forName("windows-1252");
    private static final DateTimeFormatter UTC_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'UTC'").withZone(ZoneOffset.UTC);

    public byte[] generate(PublishedEvidenceComparisonSheet sheet) {
        if (sheet == null) {
            throw new IllegalArgumentException("sheet não pode ser nula.");
        }

        PublishedEvidenceComparisonAssessment assessment = sheet.assessment();
        List<PageCanvas> pages = new ArrayList<>();
        PageCanvas firstPage = new PageCanvas();
        pages.add(firstPage);

        float headerBottomY = renderDocumentHeader(firstPage, sheet, assessment);
        float verdictBottomY = renderVerdictBanner(firstPage, assessment, headerBottomY - 8.0f);
        float reasonsBottomY = renderReasonsPanel(firstPage, assessment, verdictBottomY - 6.0f);
        float cardsTopY = reasonsBottomY - 8.0f;

        PublishedEvidence left = assessment.leftEvidence();
        PublishedEvidence right = assessment.rightEvidence();

        float leftHeight = measureCardHeight(left, COLUMN_WIDTH);
        float rightHeight = measureCardHeight(right, COLUMN_WIDTH);
        float maxPairHeight = Math.max(leftHeight, rightHeight);

        if (cardsTopY - maxPairHeight < FOOTER_SAFE_Y) {
            PageCanvas cardsPage = new PageCanvas();
            pages.add(cardsPage);
            float contBottom = renderContinuationHeader(cardsPage, sheet, assessment);
            float spreadTopY = contBottom - 10.0f;
            renderEvidenceCard(cardsPage, left, MARGIN_X, spreadTopY, COLUMN_WIDTH, 1);
            renderEvidenceCard(cardsPage, right, MARGIN_X + COLUMN_WIDTH + COLUMN_GAP, spreadTopY, COLUMN_WIDTH, 2);
        } else {
            renderEvidenceCard(firstPage, left, MARGIN_X, cardsTopY, COLUMN_WIDTH, 1);
            renderEvidenceCard(firstPage, right, MARGIN_X + COLUMN_WIDTH + COLUMN_GAP, cardsTopY, COLUMN_WIDTH, 2);
        }

        int totalPages = pages.size();
        for (int p = 0; p < totalPages; p++) {
            renderFooter(pages.get(p), assessment, p + 1, totalPages);
        }

        return assemblePdfBytes(pages);
    }

    private float renderDocumentHeader(
            PageCanvas canvas,
            PublishedEvidenceComparisonSheet sheet,
            PublishedEvidenceComparisonAssessment assessment
    ) {
        float boxHeight = 38.0f;
        float topY = PAGE_HEIGHT - 20.0f;
        float bottomY = topY - boxHeight;

        canvas.fillRect(MARGIN_X, bottomY, FULL_WIDTH, boxHeight, 0.07f, 0.12f, 0.22f);
        canvas.drawText("F2", 11.5f, 1.0f, 1.0f, 1.0f, MARGIN_X + 10.0f, topY - 14.5f, sheet.title());
        canvas.drawText(
                "F1",
                7.6f,
                0.80f,
                0.87f,
                0.96f,
                MARGIN_X + 10.0f,
                topY - 28.0f,
                "Resultados publicados externos (Grupo A — não são medições produzidas pelo Radar++) | Regra: "
                        + assessment.ruleVersion() + " | Data da análise: " + UTC_FORMATTER.format(sheet.generatedAt())
        );
        return bottomY;
    }

    private float renderContinuationHeader(
            PageCanvas canvas,
            PublishedEvidenceComparisonSheet sheet,
            PublishedEvidenceComparisonAssessment assessment
    ) {
        float topY = PAGE_HEIGHT - 20.0f;
        float bottomY = topY - 26.0f;
        canvas.fillRect(MARGIN_X, bottomY, FULL_WIDTH, 26.0f, 0.07f, 0.12f, 0.22f);
        canvas.drawText("F2", 10.0f, 1.0f, 1.0f, 1.0f, MARGIN_X + 10.0f, topY - 16.5f,
                sheet.title() + " — " + verdictTitlePt(assessment.classification()) + " (continuação)");
        return bottomY;
    }

    private float renderVerdictBanner(
            PageCanvas canvas,
            PublishedEvidenceComparisonAssessment assessment,
            float topY
    ) {
        ComparisonClassification classification = assessment.classification();
        String verdictTitle = "VEREDITO DO RADAR++: " + verdictTitlePt(classification);
        String subtitle = switch (classification) {
            case NOT_DIRECTLY_COMPARABLE ->
                    "Foram detectadas incompatibilidades conhecidas entre os metadados registrados. Não subtrair valores nem converter grandezas ou direções.";
            case INSUFFICIENT_DATA ->
                    "Não houve incompatibilidade estrutural direta entre os campos informados, mas faltam confirmações essenciais para autorizar comparação.";
            case COMPARABLE_UNDER_RECORDED_CONDITIONS ->
                    "Atenção: comparabilidade sob as condições registradas não significa concordância dos valores numéricos apresentados pelos estudos.";
        };

        float fr;
        float fg;
        float fb;
        float sr;
        float sg;
        float sb;
        float tr;
        float tg;
        float tb;
        if (classification == ComparisonClassification.COMPARABLE_UNDER_RECORDED_CONDITIONS) {
            fr = 0.92f; fg = 0.98f; fb = 0.94f;
            sr = 0.15f; sg = 0.55f; sb = 0.30f;
            tr = 0.07f; tg = 0.38f; tb = 0.19f;
        } else if (classification == ComparisonClassification.INSUFFICIENT_DATA) {
            fr = 1.00f; fg = 0.97f; fb = 0.89f;
            sr = 0.82f; sg = 0.56f; sb = 0.16f;
            tr = 0.55f; tg = 0.28f; tb = 0.02f;
        } else {
            fr = 0.99f; fg = 0.93f; fb = 0.93f;
            sr = 0.76f; sg = 0.22f; sb = 0.22f;
            tr = 0.56f; tg = 0.09f; tb = 0.09f;
        }

        List<String> subtitleLines = wrapText(subtitle, "F1", 7.6f, FULL_WIDTH - 20.0f);
        float height = 18.0f + (subtitleLines.size() * 9.5f) + 6.0f;
        float bottomY = topY - height;

        canvas.fillAndStrokeRect(MARGIN_X, bottomY, FULL_WIDTH, height, fr, fg, fb, sr, sg, sb, 0.9f);
        float cursorY = topY - 12.5f;
        canvas.drawText("F2", 9.3f, tr, tg, tb, MARGIN_X + 10.0f, cursorY, verdictTitle);
        cursorY -= 11.5f;
        for (String line : subtitleLines) {
            canvas.drawText("F1", 7.6f, 0.20f, 0.23f, 0.28f, MARGIN_X + 10.0f, cursorY, line);
            cursorY -= 9.5f;
        }
        return bottomY;
    }

    private float renderReasonsPanel(
            PageCanvas canvas,
            PublishedEvidenceComparisonAssessment assessment,
            float topY
    ) {
        List<ComparisonReason> incompatibilities = assessment.reasons().stream()
                .filter(r -> r.category() == ComparisonReasonCategory.INCOMPATIBILITY)
                .toList();
        List<ComparisonReason> insufficiencies = assessment.reasons().stream()
                .filter(r -> r.category() == ComparisonReasonCategory.INSUFFICIENCY)
                .toList();

        float colInnerWidth = COLUMN_WIDTH - 16.0f;
        List<String> leftLines = formatReasonGroupLines(
                incompatibilities,
                "Nenhuma incompatibilidade identificada entre os critérios avaliados.",
                colInnerWidth
        );
        List<String> rightLines = formatReasonGroupLines(
                insufficiencies,
                "Nenhuma pendência de confirmação identificada entre os critérios avaliados.",
                colInnerWidth
        );

        int maxLines = Math.max(leftLines.size(), rightLines.size());
        float panelHeight = 30.0f + (maxLines * 8.4f) + 6.0f;
        float bottomY = topY - panelHeight;

        // Outer box + section title
        canvas.fillAndStrokeRect(MARGIN_X, bottomY, FULL_WIDTH, panelHeight, 0.97f, 0.98f, 0.99f, 0.80f, 0.84f, 0.89f, 0.7f);
        canvas.drawText(
                "F2",
                8.2f,
                0.08f,
                0.15f,
                0.28f,
                MARGIN_X + 8.0f,
                topY - 11.0f,
                "Por que o Radar++ chegou a essa conclusão?"
        );

        float rightX = MARGIN_X + COLUMN_WIDTH + COLUMN_GAP;
        canvas.drawText(
                "F2",
                7.3f,
                0.56f,
                0.12f,
                0.12f,
                MARGIN_X + 8.0f,
                topY - 22.0f,
                "O que impede a comparação direta (" + incompatibilities.size() + ")"
        );
        canvas.drawText(
                "F2",
                7.3f,
                0.55f,
                0.30f,
                0.04f,
                rightX + 8.0f,
                topY - 22.0f,
                "O que ainda não foi confirmado (" + insufficiencies.size() + ")"
        );

        float leftY = topY - 31.5f;
        for (String line : leftLines) {
            canvas.drawText("F1", 6.9f, 0.16f, 0.19f, 0.24f, MARGIN_X + 8.0f, leftY, line);
            leftY -= 8.4f;
        }

        float rightY = topY - 31.5f;
        for (String line : rightLines) {
            canvas.drawText("F1", 6.9f, 0.16f, 0.19f, 0.24f, rightX + 8.0f, rightY, line);
            rightY -= 8.4f;
        }

        return bottomY;
    }

    private List<String> formatReasonGroupLines(
            List<ComparisonReason> reasons,
            String emptyMessage,
            float maxWidthPt
    ) {
        if (reasons.isEmpty()) {
            return wrapText(emptyMessage, "F1", 6.9f, maxWidthPt);
        }
        List<String> lines = new ArrayList<>();
        for (ComparisonReason reason : reasons) {
            String item = "- " + reason.message();
            lines.addAll(wrapText(item, "F1", 6.9f, maxWidthPt));
        }
        return lines;
    }

    private List<CardLine> buildCardLines(PublishedEvidence evidence, float cardWidth) {
        float innerWidth = cardWidth - 18.0f;
        List<CardLine> lines = new ArrayList<>();

        addWrappedField(lines, "Origem", evidence.evidenceOrigin().labelPt() + " (não é medição produzida pelo Radar++)", innerWidth, true);
        addWrappedField(lines, "Recorte / Área", evidence.spatialScopeText() + " | " + evidence.reportedPointOrArea(), innerWidth, false);
        if (evidence.sensorPlatform() != null && !evidence.sensorPlatform().isBlank()) {
            addWrappedField(lines, "Sensor / Órbita", evidence.sensorPlatform(), innerWidth, false);
        }
        addWrappedField(lines, "Grandeza", evidence.quantityMeasured(), innerWidth, true);
        addWrappedField(lines, "Direção", evidence.measurementDirection(), innerWidth, true);
        addWrappedField(lines, "Unidade e Período", evidence.unit() + " | " + evidence.observationPeriod(), innerWidth, true);
        addWrappedField(lines, "Valor reportado", evidence.reportedValueSummary(), innerWidth, false);

        if (evidence.observations() != null && !evidence.observations().isEmpty()) {
            lines.add(new CardLine("Leituras / intervalos originais:", "F2", 7.1f, 0.12f, 0.22f, 0.42f, 8.6f, null));
            for (PublishedEvidenceObservation obs : evidence.observations()) {
                String formattedValue = formatObservationValueWithUnit(obs.valueText(), obs.unit());
                String obsLine = String.format(
                        Locale.ROOT,
                        "%d) %s | Período: %s%s",
                        obs.displayOrder(),
                        formattedValue,
                        obs.periodText(),
                        (obs.notes() != null && !obs.notes().isBlank()) ? " — " + obs.notes() : ""
                );
                for (String wrapped : wrapText(obsLine, "F1", 6.8f, innerWidth - 6.0f)) {
                    lines.add(new CardLine("  " + wrapped, "F1", 6.8f, 0.15f, 0.19f, 0.25f, 8.2f, null));
                }
            }
        }

        addWrappedField(lines, "Convenção de sinal", evidence.signConvention(), innerWidth, false);
        addWrappedField(
                lines,
                "Referência espacial",
                evidence.spatialReference() + " [Status: " + evidence.spatialReferenceStatus().labelPt() + "]",
                innerWidth,
                false
        );
        addWrappedField(lines, "Localização no artigo", evidence.sourceLocation(), innerWidth, false);
        addUnbrokenSourceUrlLine(lines, evidence.sourceUrl(), innerWidth);
        addWrappedField(lines, "Limitações / Notas", evidence.observationsAndLimitations(), innerWidth, false);

        return lines;
    }

    private void addWrappedField(
            List<CardLine> target,
            String label,
            String value,
            float innerWidth,
            boolean emphasize
    ) {
        String prefix = label + ": ";
        String font = emphasize ? "F2" : "F1";
        float fontSize = 7.0f;
        float r = emphasize ? 0.08f : 0.15f;
        float g = emphasize ? 0.16f : 0.18f;
        float b = emphasize ? 0.30f : 0.24f;

        List<String> wrapped = wrapText(prefix + value, font, fontSize, innerWidth);
        for (int i = 0; i < wrapped.size(); i++) {
            target.add(new CardLine(
                    wrapped.get(i),
                    (i == 0 && !emphasize) ? "F2" : font,
                    fontSize,
                    r,
                    g,
                    b,
                    8.5f,
                    null
            ));
        }
    }

    private void addUnbrokenSourceUrlLine(List<CardLine> target, String url, float innerWidth) {
        target.add(new CardLine("Fonte (link clicável):", "F2", 7.0f, 0.08f, 0.26f, 0.62f, 8.3f, null));
        String cleanUrl = (url == null) ? "" : url.trim();
        float estimatedWidthAt7 = cleanUrl.length() * 0.54f * 7.0f;
        float urlFontSize = 7.0f;
        if (estimatedWidthAt7 > innerWidth && !cleanUrl.isEmpty()) {
            urlFontSize = Math.max(4.6f, (innerWidth - 4.0f) / (cleanUrl.length() * 0.55f));
        }
        target.add(new CardLine(cleanUrl, "F1", urlFontSize, 0.08f, 0.28f, 0.65f, urlFontSize + 2.0f, cleanUrl));
    }

    private float measureCardHeight(PublishedEvidence evidence, float cardWidth) {
        List<CardLine> lines = buildCardLines(evidence, cardWidth);
        float total = 22.0f; // card header bar
        for (CardLine line : lines) {
            total += line.advance();
        }
        return total + 10.0f;
    }

    private void renderEvidenceCard(
            PageCanvas canvas,
            PublishedEvidence evidence,
            float x,
            float topY,
            float width,
            int indexNumber
    ) {
        List<CardLine> lines = buildCardLines(evidence, width);
        float bodyHeight = 10.0f;
        for (CardLine line : lines) {
            bodyHeight += line.advance();
        }
        float headerHeight = 22.0f;
        float totalHeight = headerHeight + bodyHeight;
        float bottomY = topY - totalHeight;

        canvas.fillAndStrokeRect(x, bottomY, width, totalHeight, 0.99f, 0.99f, 1.0f, 0.78f, 0.82f, 0.88f, 0.8f);
        canvas.fillRect(x, topY - headerHeight, width, headerHeight, 0.93f, 0.95f, 0.98f);
        canvas.drawLine(x, topY - headerHeight, x + width, topY - headerHeight, 0.78f, 0.82f, 0.88f, 0.7f);

        String cardTitle = String.format(Locale.ROOT, "Evidência #%d — %s", indexNumber, evidence.bibliographicReference());
        List<String> titleLines = wrapText(cardTitle, "F2", 8.5f, width - 16.0f);
        canvas.drawText("F2", 8.5f, 0.08f, 0.14f, 0.25f, x + 9.0f, topY - 14.5f,
                titleLines.isEmpty() ? cardTitle : titleLines.get(0));

        float cursorY = topY - headerHeight - 10.0f;
        for (CardLine line : lines) {
            canvas.drawText(line.font(), line.size(), line.r(), line.g(), line.b(), x + 9.0f, cursorY, line.text());
            if (line.uriLink() != null) {
                canvas.addUriLink(x + 9.0f, cursorY - 2.0f, width - 18.0f, line.advance(), line.uriLink());
            }
            cursorY -= line.advance();
        }
    }

    private void renderFooter(
            PageCanvas canvas,
            PublishedEvidenceComparisonAssessment assessment,
            int pageNumber,
            int totalPages
    ) {
        canvas.drawLine(MARGIN_X, 26.0f, PAGE_WIDTH - MARGIN_X, 26.0f, 0.80f, 0.84f, 0.89f, 0.6f);
        canvas.drawText(
                "F3",
                6.9f,
                0.35f,
                0.40f,
                0.48f,
                MARGIN_X,
                16.0f,
                "Radar++ (" + assessment.ruleVersion() + ") | Veredito: " + verdictTitlePt(assessment.classification())
                        + " | Evidências externas publicadas — não produzidas por processamento InSAR do Radar++."
        );
        String pageLabel = String.format(Locale.ROOT, "Página %d/%d", pageNumber, totalPages);
        canvas.drawText("F1", 7.1f, 0.35f, 0.40f, 0.48f, PAGE_WIDTH - MARGIN_X - 48.0f, 16.0f, pageLabel);
    }

    public static String formatObservationValueWithUnit(String valueText, String unit) {
        String cleanValue = (valueText == null) ? "" : valueText.trim();
        String cleanUnit = (unit == null) ? "" : unit.trim();
        if (cleanUnit.isEmpty()) {
            return cleanValue;
        }
        if (cleanValue.toLowerCase(Locale.ROOT).contains(cleanUnit.toLowerCase(Locale.ROOT))) {
            return cleanValue;
        }
        Matcher matcher = VALUE_WITH_TRAILING_QUALIFIER.matcher(cleanValue);
        if (matcher.matches()) {
            return matcher.group(1).trim() + " " + cleanUnit + " " + matcher.group(2).trim();
        }
        return cleanValue + " " + cleanUnit;
    }

    private static String verdictTitlePt(ComparisonClassification classification) {
        return switch (classification) {
            case NOT_DIRECTLY_COMPARABLE -> "Não comparável diretamente";
            case INSUFFICIENT_DATA -> "Dados insuficientes";
            case COMPARABLE_UNDER_RECORDED_CONDITIONS -> "Comparável sob as condições registradas";
        };
    }

    private List<String> wrapText(String rawText, String font, float fontSize, float maxWidthPt) {
        if (rawText == null || rawText.isBlank()) {
            return List.of("");
        }
        String normalized = rawText.replace('\r', ' ').replace('\n', ' ').trim();
        float charWidth = ("F2".equals(font) ? 0.55f : 0.52f) * fontSize;
        int maxChars = Math.max(20, (int) Math.floor(maxWidthPt / charWidth));

        List<String> result = new ArrayList<>();
        String[] tokens = normalized.split("\\s+");
        StringBuilder current = new StringBuilder();

        for (String token : tokens) {
            if (token.length() > maxChars) {
                if (!current.isEmpty()) {
                    result.add(current.toString());
                    current.setLength(0);
                }
                for (String piece : breakLongToken(token, maxChars)) {
                    result.add(piece);
                }
                continue;
            }
            if (current.isEmpty()) {
                current.append(token);
            } else if (current.length() + 1 + token.length() <= maxChars) {
                current.append(' ').append(token);
            } else {
                result.add(current.toString());
                current.setLength(0);
                current.append(token);
            }
        }
        if (!current.isEmpty()) {
            result.add(current.toString());
        }
        return result;
    }

    private List<String> breakLongToken(String token, int maxChars) {
        List<String> parts = new ArrayList<>();
        int index = 0;
        while (index < token.length()) {
            int end = Math.min(index + maxChars, token.length());
            if (end < token.length()) {
                int splitAt = -1;
                for (int i = end - 1; i > index + 8; i--) {
                    char ch = token.charAt(i);
                    if (ch == '/' || ch == '?' || ch == '&' || ch == '#' || ch == '-' || ch == '_') {
                        splitAt = i + 1;
                        break;
                    }
                }
                if (splitAt > index) {
                    end = splitAt;
                }
            }
            parts.add(token.substring(index, end));
            index = end;
        }
        return parts;
    }

    private byte[] assemblePdfBytes(List<PageCanvas> pages) {
        List<byte[]> objects = new ArrayList<>();

        objects.add("<< /Type /Catalog /Pages 2 0 R >>".getBytes(StandardCharsets.US_ASCII));
        int pagesPlaceholderIndex = 1;
        objects.add(new byte[0]);
        objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>".getBytes(StandardCharsets.US_ASCII));
        objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>".getBytes(StandardCharsets.US_ASCII));
        objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Oblique /Encoding /WinAnsiEncoding >>".getBytes(StandardCharsets.US_ASCII));

        List<Integer> pageObjectIds = new ArrayList<>();
        for (PageCanvas page : pages) {
            byte[] streamBytes = page.content().toString().getBytes(StandardCharsets.US_ASCII);
            int contentObjId = objects.size() + 1;
            ByteArrayOutputStream contentObj = new ByteArrayOutputStream();
            writeAscii(contentObj, "<< /Length " + streamBytes.length + " >>\nstream\n");
            contentObj.writeBytes(streamBytes);
            writeAscii(contentObj, "\nendstream");
            objects.add(contentObj.toByteArray());

            List<Integer> annotObjIds = new ArrayList<>();
            for (UriAnnotation link : page.links()) {
                int annotId = objects.size() + 1;
                String annotBody = String.format(
                        Locale.ROOT,
                        "<< /Type /Annot /Subtype /Link /Rect [%.2f %.2f %.2f %.2f] /Border [0 0 0] /A << /S /URI /URI %s >> >>",
                        link.x(), link.y(), link.x() + link.w(), link.y() + link.h(), toPdfLiteralString(link.uri())
                );
                objects.add(annotBody.getBytes(StandardCharsets.US_ASCII));
                annotObjIds.add(annotId);
            }

            int pageObjId = objects.size() + 1;
            StringBuilder pageDict = new StringBuilder();
            pageDict.append("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ")
                    .append(formatNum(PAGE_WIDTH)).append(' ').append(formatNum(PAGE_HEIGHT)).append("] ")
                    .append("/Resources << /Font << /F1 3 0 R /F2 4 0 R /F3 5 0 R >> >> ")
                    .append("/Contents ").append(contentObjId).append(" 0 R ");
            if (!annotObjIds.isEmpty()) {
                pageDict.append("/Annots [");
                for (Integer annotId : annotObjIds) {
                    pageDict.append(annotId).append(" 0 R ");
                }
                pageDict.append("] ");
            }
            pageDict.append(">>");
            objects.add(pageDict.toString().getBytes(StandardCharsets.US_ASCII));
            pageObjectIds.add(pageObjId);
        }

        StringBuilder kids = new StringBuilder();
        for (Integer id : pageObjectIds) {
            kids.append(id).append(" 0 R ");
        }
        String pagesDict = "<< /Type /Pages /Kids [" + kids.toString().trim() + "] /Count " + pageObjectIds.size() + " >>";
        objects.set(pagesPlaceholderIndex, pagesDict.getBytes(StandardCharsets.US_ASCII));

        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        writeAscii(pdf, "%PDF-1.4\n");
        pdf.writeBytes(new byte[]{'%', (byte) 0xE2, (byte) 0xE3, (byte) 0xCF, (byte) 0xD3, '\n'});

        List<Integer> offsets = new ArrayList<>();
        for (int i = 0; i < objects.size(); i++) {
            offsets.add(pdf.size());
            writeAscii(pdf, (i + 1) + " 0 obj\n");
            pdf.writeBytes(objects.get(i));
            writeAscii(pdf, "\nendobj\n");
        }

        int xrefStart = pdf.size();
        writeAscii(pdf, "xref\n");
        writeAscii(pdf, "0 " + (objects.size() + 1) + "\n");
        writeAscii(pdf, "0000000000 65535 f \n");
        for (Integer offset : offsets) {
            writeAscii(pdf, String.format(Locale.ROOT, "%010d 00000 n \n", offset));
        }

        writeAscii(pdf, "trailer\n");
        writeAscii(pdf, "<< /Size " + (objects.size() + 1) + " /Root 1 0 R >>\n");
        writeAscii(pdf, "startxref\n");
        writeAscii(pdf, xrefStart + "\n");
        writeAscii(pdf, "%%EOF\n");
        return pdf.toByteArray();
    }

    private static void writeAscii(ByteArrayOutputStream out, String text) {
        out.writeBytes(text.getBytes(StandardCharsets.US_ASCII));
    }

    private static String formatNum(float value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static String toPdfLiteralString(String text) {
        String sanitized = sanitizeForWinAnsi(text);
        ByteBuffer encoded;
        try {
            encoded = WIN_ANSI.newEncoder()
                    .onMalformedInput(CodingErrorAction.REPLACE)
                    .onUnmappableCharacter(CodingErrorAction.REPLACE)
                    .replaceWith(new byte[]{' '})
                    .encode(CharBuffer.wrap(sanitized));
        } catch (java.nio.charset.CharacterCodingException ex) {
            encoded = ByteBuffer.wrap(sanitized.getBytes(StandardCharsets.ISO_8859_1));
        }

        StringBuilder sb = new StringBuilder("(");
        while (encoded.hasRemaining()) {
            int b = encoded.get() & 0xFF;
            if (b == '(' || b == ')' || b == '\\') {
                sb.append('\\').append((char) b);
            } else if (b >= 32 && b <= 126) {
                sb.append((char) b);
            } else {
                sb.append(String.format(Locale.ROOT, "\\%03o", b));
            }
        }
        sb.append(')');
        return sb.toString();
    }

    private static String sanitizeForWinAnsi(String text) {
        if (text == null) {
            return "";
        }
        return text
                .replace('\u2212', '-')
                .replace("\u2192", "->")
                .replace('\u2022', '*')
                .replace('\u00A0', ' ');
    }

    private record CardLine(
            String text,
            String font,
            float size,
            float r,
            float g,
            float b,
            float advance,
            String uriLink
    ) {
    }

    private record UriAnnotation(float x, float y, float w, float h, String uri) {
    }

    private static final class PageCanvas {
        private final StringBuilder content = new StringBuilder();
        private final List<UriAnnotation> links = new ArrayList<>();

        void fillRect(float x, float y, float w, float h, float r, float g, float b) {
            content.append(String.format(Locale.ROOT, "%.3f %.3f %.3f rg %.2f %.2f %.2f %.2f re f\n", r, g, b, x, y, w, h));
        }

        void fillAndStrokeRect(
                float x, float y, float w, float h,
                float fr, float fg, float fb,
                float sr, float sg, float sb,
                float strokeWidth
        ) {
            content.append(String.format(
                    Locale.ROOT,
                    "%.3f %.3f %.3f rg %.3f %.3f %.3f RG %.2f w %.2f %.2f %.2f %.2f re B\n",
                    fr, fg, fb, sr, sg, sb, strokeWidth, x, y, w, h
            ));
        }

        void drawLine(float x1, float y1, float x2, float y2, float r, float g, float b, float strokeWidth) {
            content.append(String.format(
                    Locale.ROOT,
                    "%.3f %.3f %.3f RG %.2f w %.2f %.2f m %.2f %.2f l S\n",
                    r, g, b, strokeWidth, x1, y1, x2, y2
            ));
        }

        void drawText(String font, float size, float r, float g, float b, float x, float y, String text) {
            content.append("BT ")
                    .append('/').append(font).append(' ').append(formatNum(size)).append(" Tf ")
                    .append(String.format(Locale.ROOT, "%.3f %.3f %.3f rg ", r, g, b))
                    .append("1 0 0 1 ").append(formatNum(x)).append(' ').append(formatNum(y)).append(" Tm ")
                    .append(toPdfLiteralString(text)).append(" Tj ET\n");
        }

        void addUriLink(float x, float y, float w, float h, String uri) {
            links.add(new UriAnnotation(x, y, w, h, uri));
        }

        StringBuilder content() {
            return content;
        }

        List<UriAnnotation> links() {
            return links;
        }
    }
}
