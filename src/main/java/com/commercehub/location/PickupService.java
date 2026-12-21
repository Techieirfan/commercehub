package com.commercehub.location;

import com.commercehub.common.ApiException;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.context.annotation.Profile;
import org.springframework.data.geo.*;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.connection.RedisGeoCommands;

@Service
class PickupService{
    record View(Long id,String name,double latitude,double longitude,double distanceKm){}
    private final PickupRepository repository;private final GeoIndex index;
    PickupService(PickupRepository repository,GeoIndex index){this.repository=repository;this.index=index;}
    @Transactional
    View add(String name,double latitude,double longitude){
        check(latitude,longitude);
        PickupPoint p=repository.saveAndFlush(new PickupPoint(name,latitude,longitude));
        index.add(p);return view(p,0);
    }
    @Transactional(readOnly=true)
    List<View> nearby(double latitude,double longitude,double radius){
        check(latitude,longitude);
        if(!Double.isFinite(radius)||radius<=0||radius>100)throw ApiException.invalid("Radius must be between 0 and 100 km");
        return index.nearby(repository,latitude,longitude,radius).stream()
            .map(p->view(p,distance(latitude,longitude,p.getLatitude(),p.getLongitude())))
            .filter(v->v.distanceKm()<=radius).sorted(Comparator.comparingDouble(View::distanceKm)).toList();
    }
    static void check(double lat,double lon){
        if(!Double.isFinite(lat)||!Double.isFinite(lon)||lat < -85.05112878||lat>85.05112878||lon < -180||lon>180)
            throw ApiException.invalid("Coordinates are outside the supported geo-index range");
    }
    static double distance(double a,double b,double c,double d){
        double x=Math.toRadians(c-a),y=Math.toRadians(d-b);
        double h=Math.pow(Math.sin(x/2),2)+Math.cos(Math.toRadians(a))*Math.cos(Math.toRadians(c))*Math.pow(Math.sin(y/2),2);
        return 6371.0088*2*Math.asin(Math.min(1,Math.sqrt(h)));
    }
    private View view(PickupPoint p,double distance){return new View(p.getId(),p.getName(),p.getLatitude(),p.getLongitude(),distance);}
}

interface GeoIndex{
    void add(PickupPoint point);
    List<PickupPoint> nearby(PickupRepository repository,double lat,double lon,double radius);
}
@Service @Profile("!mysql")
class LocalGeoIndex implements GeoIndex{
    public void add(PickupPoint point){}
    public List<PickupPoint> nearby(PickupRepository repository,double lat,double lon,double radius){return repository.findAll();}
}
@Service @Profile("mysql")
class RedisGeoIndex implements GeoIndex{
    private static final String GEO_KEY="pickup-points:geo";
    private final StringRedisTemplate redis;
    RedisGeoIndex(StringRedisTemplate redis){this.redis=redis;}
    public void add(PickupPoint point){redis.opsForGeo().add(GEO_KEY,new Point(point.getLongitude(),point.getLatitude()),point.getId().toString());}
    public List<PickupPoint> nearby(PickupRepository repository,double lat,double lon,double radius){
        // Rebuild if an existing database has no index, e.g. Redis was flushed.
        if(Boolean.FALSE.equals(redis.hasKey(GEO_KEY)))repository.findAll().forEach(this::add);
        var matches=redis.opsForGeo().radius(GEO_KEY,new Circle(new Point(lon,lat),new Distance(radius,Metrics.KILOMETERS)),
            RedisGeoCommands.GeoRadiusCommandArgs.newGeoRadiusArgs().sortAscending());
        if(matches==null)return List.of();
        var ids=matches.getContent().stream().map(x->Long.valueOf(x.getContent().getName())).toList();
        return repository.findAllById(ids);
    }
}
