package com.commercehub.location;
import com.commercehub.common.BaseEntity;
import jakarta.persistence.*;

@Entity @Table(name="pickup_points")
class PickupPoint extends BaseEntity{
    @Column(nullable=false,length=120) private String name;
    @Column(nullable=false) private double latitude;
    @Column(nullable=false) private double longitude;
    protected PickupPoint(){}
    PickupPoint(String name,double latitude,double longitude){this.name=name;this.latitude=latitude;this.longitude=longitude;}
    String getName(){return name;}double getLatitude(){return latitude;}double getLongitude(){return longitude;}
}
