package com.dustu.user.entity;

import com.dustu.common.entity.UpdatableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.locationtech.jts.geom.Point;

/** Ev, iş gibi kayıtlı bir konum ve arama mesafesi. */
@Entity
@Table(name = "user_locations")
public class UserLocation extends UpdatableEntity {

    public static final int MIN_RADIUS_M = 500;
    public static final int MAX_RADIUS_M = 50_000;
    public static final int DEFAULT_RADIUS_M = 5000;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private User user;

    @Column(nullable = false)
    private String title;

    @JdbcTypeCode(SqlTypes.GEOGRAPHY)
    @Column(nullable = false)
    private Point location;

    @Column(name = "radius_m", nullable = false)
    private int radiusM = DEFAULT_RADIUS_M;

    @Column(name = "is_default", nullable = false)
    private boolean defaultLocation;

    protected UserLocation() {
    }

    public UserLocation(User user, String title, Point location) {
        this.user = user;
        this.title = title;
        this.location = location;
    }

    public User getUser() {
        return user;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Point getLocation() {
        return location;
    }

    public void setLocation(Point location) {
        this.location = location;
    }

    public int getRadiusM() {
        return radiusM;
    }

    public void setRadiusM(int radiusM) {
        this.radiusM = radiusM;
    }

    public boolean isDefaultLocation() {
        return defaultLocation;
    }

    public void setDefaultLocation(boolean defaultLocation) {
        this.defaultLocation = defaultLocation;
    }
}
