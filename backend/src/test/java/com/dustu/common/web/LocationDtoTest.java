package com.dustu.common.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.locationtech.jts.geom.Point;

class LocationDtoTest {

    @Test
    @DisplayName("Konum noktaya çevrilince boylam x, enlem y olur ve geri alınabilir")
    void convertsToPointAndBack() {
        LocationDto istanbul = new LocationDto(41.01, 28.97);

        Point point = istanbul.toPoint();

        assertThat(point.getX()).isEqualTo(28.97);
        assertThat(point.getY()).isEqualTo(41.01);
        assertThat(point.getSRID()).isEqualTo(4326);
        assertThat(LocationDto.from(point)).isEqualTo(istanbul);
    }
}
