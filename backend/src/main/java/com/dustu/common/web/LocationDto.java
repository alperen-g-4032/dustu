package com.dustu.common.web;

import jakarta.validation.constraints.NotNull;
import org.hibernate.validator.constraints.Range;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;

/** İstek ve yanıtlardaki konum. */
public record LocationDto(
        @NotNull @Range(min = -90, max = 90) Double latitude,
        @NotNull @Range(min = -180, max = 180) Double longitude) {

    private static final GeometryFactory WGS84 = new GeometryFactory(new PrecisionModel(), 4326);

    public static LocationDto from(Point point) {
        return new LocationDto(point.getY(), point.getX());
    }

    /** PostGIS noktasında önce boylam (x), sonra enlem (y) gelir. */
    public Point toPoint() {
        return WGS84.createPoint(new Coordinate(longitude, latitude));
    }
}
