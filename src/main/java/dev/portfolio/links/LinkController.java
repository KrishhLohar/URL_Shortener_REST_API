package dev.portfolio.links;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.server.ResponseStatusException;
import java.net.URI;
import java.nio.file.*;
import java.security.SecureRandom;
import java.sql.*;
import java.time.Instant;
import java.util.*;

@RestController
public class LinkController {
    private final String database;
    private final SecureRandom random = new SecureRandom();
    public record Link(String code,String url,String title,long clicks,String createdAt) {}
    public record Create(String url,String title) {}
    public LinkController() throws Exception {
        Path path=Path.of(System.getProperty("links.db","data/links.db"));
        Files.createDirectories(path.toAbsolutePath().getParent());
        database="jdbc:sqlite:"+path.toAbsolutePath();
        try(var c=connection();var s=c.createStatement()) {
            s.execute("CREATE TABLE IF NOT EXISTS links(code TEXT PRIMARY KEY,url TEXT NOT NULL,title TEXT NOT NULL,clicks INTEGER NOT NULL DEFAULT 0,created_at TEXT NOT NULL)");
        }
    }
    private Connection connection() throws SQLException {
        Connection c=DriverManager.getConnection(database);
        try(var s=c.createStatement()){s.execute("PRAGMA busy_timeout=10000");}
        return c;
    }
    private Link row(ResultSet r)throws SQLException{return new Link(r.getString(1),r.getString(2),r.getString(3),r.getLong(4),r.getString(5));}
    @GetMapping("/api/links") public List<Link> list() throws SQLException {
        try(var c=connection();var s=c.createStatement();var r=s.executeQuery("SELECT * FROM links ORDER BY created_at DESC,code")) {
            List<Link> result=new ArrayList<>();while(r.next())result.add(row(r));return result;
        }
    }
    @PostMapping("/api/links") public ResponseEntity<Link> create(@RequestBody Create input) throws SQLException {
        String url=input.url()==null?"":input.url().trim();
        try { URI uri=URI.create(url);if(url.length()>4096 || uri.getHost()==null || uri.getUserInfo()!=null || !Set.of("http","https").contains(uri.getScheme().toLowerCase(Locale.ROOT)))throw new IllegalArgumentException(); }
        catch(Exception e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Enter an absolute http:// or https:// URL without credentials.");}
        String title=input.title()==null?"":input.title().trim();
        if(title.length()>120)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Title must be 120 characters or fewer.");
        for(int attempt=0;attempt<20;attempt++) {
            String code=randomCode();String now=Instant.now().toString();
            try(var c=connection();var s=c.prepareStatement("INSERT INTO links(code,url,title,created_at) VALUES(?,?,?,?)")) {
                s.setString(1,code);s.setString(2,url);s.setString(3,title);s.setString(4,now);s.executeUpdate();
                return ResponseEntity.status(201).body(new Link(code,url,title,0,now));
            }catch(SQLException e){if(e.getErrorCode()!=19)throw e;}
        }throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Could not allocate a short code; retry.");
    }
    protected String randomCode(){String alphabet="abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";StringBuilder b=new StringBuilder();for(int i=0;i<7;i++)b.append(alphabet.charAt(random.nextInt(alphabet.length())));return b.toString();}
    @GetMapping("/api/links/{code}") public Link inspect(@PathVariable String code)throws SQLException {
        try(var c=connection();var s=c.prepareStatement("SELECT * FROM links WHERE code=?")){s.setString(1,code);try(var r=s.executeQuery()){if(!r.next())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Link not found.");return row(r);}}
    }
    @GetMapping("/s/{code}") public ResponseEntity<Void> redirect(@PathVariable String code)throws SQLException {
        try(var c=connection()) {
            c.setAutoCommit(false);
            try(var s=c.prepareStatement("UPDATE links SET clicks=clicks+1 WHERE code=? RETURNING url")) {
                s.setString(1,code);String url;
                try(var r=s.executeQuery()){if(!r.next())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"This link no longer exists.");url=r.getString(1);}
                c.commit();return ResponseEntity.status(307).location(URI.create(url)).cacheControl(CacheControl.noStore()).build();
            }
        }
    }
    @DeleteMapping("/api/links/{code}") public ResponseEntity<Void> delete(@PathVariable String code)throws SQLException {
        try(var c=connection();var s=c.prepareStatement("DELETE FROM links WHERE code=?")){s.setString(1,code);if(s.executeUpdate()==0)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Link not found.");}
        return ResponseEntity.noContent().build();
    }
}
