package com.ass.br.apiradar.evidence.domain.model;

import com.ass.br.apiradar.shared.domain.exceptions.InvalidGeometryException;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.Geometry;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.Polygon;
import org.locationtech.jts.geom.PrecisionModel;
import org.locationtech.jts.io.WKTReader;

import java.io.Serializable;

/**
 * Geometria geográfica WGS 84 (EPSG:4326) restrita a Point ou Polygon válido para observações LOS.
 */
public record ObservationGeometry(String wkt, Geometry jtsGeometry) implements Serializable {

    private static final GeometryFactory GF = new GeometryFactory(new PrecisionModel(), 4326);

    public ObservationGeometry {
        if (wkt == null || wkt.isBlank()) {
            throw new InvalidGeometryException("Geometria de observação WKT não pode ser nula ou vazia.");
        }
        if (jtsGeometry == null) {
            throw new InvalidGeometryException("Geometria JTS de observação não pode ser nula.");
        }
    }

    public static ObservationGeometry fromWkt(String wkt) {
        if (wkt == null || wkt.isBlank()) {
            throw new InvalidGeometryException("Geometria de observação WKT não pode ser nula ou vazia.");
        }
        try {
            WKTReader reader = new WKTReader(GF);
            Geometry geom = reader.read(wkt.trim());
            return fromJts(geom);
        } catch (InvalidGeometryException e) {
            throw e;
        } catch (Exception e) {
            throw new InvalidGeometryException("Falha ao interpretar geometria WKT de observação: " + e.getMessage(), e);
        }
    }

    public static ObservationGeometry fromJts(Geometry geometry) {
        if (geometry == null) {
            throw new InvalidGeometryException("Geometria JTS de observação não pode ser nula.");
        }
        if (!(geometry instanceof Point) && !(geometry instanceof Polygon)) {
            throw new InvalidGeometryException(
                    "Geometria de observação deve ser POINT ou POLYGON, recebido: " + geometry.getGeometryType()
            );
        }
        if (geometry.isEmpty() || !geometry.isValid()) {
            throw new InvalidGeometryException("Geometria de observação é vazia ou topologicamente inválida.");
        }
        for (Coordinate coord : geometry.getCoordinates()) {
            if (Double.isNaN(coord.x) || Double.isNaN(coord.y)
                    || coord.x < -180.0 || coord.x > 180.0
                    || coord.y < -90.0 || coord.y > 90.0) {
                throw new InvalidGeometryException("Coordenada de observação fora dos limites WGS 84 (EPSG:4326).");
            }
        }
        geometry.setSRID(4326);
        return new ObservationGeometry(geometry.toText(), geometry);
    }
}
