package com.commercehub.auth;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

public interface SessionStore {
    void put(String jti, String subject, Duration ttl);
    boolean valid(String jti,String subject);
    void remove(String jti);
}

@Component
@Profile("!mysql")
class InMemorySessions implements SessionStore {
    private record Entry(String subject,Instant expiresAt){}
    private final ConcurrentHashMap<String,Entry> sessions=new ConcurrentHashMap<>();
    public void put(String jti,String subject,Duration ttl){
        sessions.entrySet().removeIf(e -> e.getValue().expiresAt().isBefore(Instant.now()));
        sessions.put(jti,new Entry(subject,Instant.now().plus(ttl)));
    }
    public boolean valid(String jti,String subject){
        Entry entry=sessions.get(jti);
        if(entry==null) return false;
        if(!entry.expiresAt().isAfter(Instant.now())) { sessions.remove(jti,entry); return false; }
        return entry.subject().equals(subject);
    }
    public void remove(String jti){sessions.remove(jti);}
}

@Component
@Profile("mysql")
class RedisSessions implements SessionStore {
    private final StringRedisTemplate redis;
    RedisSessions(StringRedisTemplate redis){this.redis=redis;}
    private String key(String id){return "auth:session:"+id;}
    public void put(String jti,String subject,Duration ttl){redis.opsForValue().set(key(jti),subject,ttl);}
    public boolean valid(String jti,String subject){return subject.equals(redis.opsForValue().get(key(jti)));}
    public void remove(String jti){redis.delete(key(jti));}
}
