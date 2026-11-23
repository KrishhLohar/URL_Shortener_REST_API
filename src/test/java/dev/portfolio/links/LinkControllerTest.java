package dev.portfolio.links;
import org.junit.jupiter.api.*;
import java.nio.file.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
class LinkControllerTest {
 LinkController app;
 @BeforeEach void setup()throws Exception{System.setProperty("links.db",Files.createTempDirectory("links-test").resolve("db.sqlite").toString());app=new LinkController();}
 @Test void lifecycleAndValidation()throws Exception{
  assertThrows(Exception.class,()->app.create(new LinkController.Create("javascript:alert(1)","unsafe")));
  var l=app.create(new LinkController.Create("https://example.com/hello","Example")).getBody();assertNotNull(l);assertEquals(307,app.redirect(l.code()).getStatusCode().value());assertEquals(1,app.inspect(l.code()).clicks());
  assertEquals(l.url(),new LinkController().inspect(l.code()).url());app.delete(l.code());assertThrows(Exception.class,()->app.inspect(l.code()));
 }
 @Test void concurrentVisits()throws Exception{
  var l=app.create(new LinkController.Create("https://example.com","")).getBody();try(var pool=Executors.newFixedThreadPool(8)){var tasks=new java.util.ArrayList<Future<?>>();for(int i=0;i<40;i++)tasks.add(pool.submit(()->{try{app.redirect(l.code());}catch(Exception e){throw new RuntimeException(e);}}));for(var f:tasks)f.get();}assertEquals(40,app.inspect(l.code()).clicks());
 }
 @Test void collisionsRetryWithoutOverwrite()throws Exception{
  app=new LinkController(){int count=0;protected String randomCode(){return count++<2?"fixed01":"fixed02";}};
  var a=app.create(new LinkController.Create("https://example.com/a","")).getBody();var b=app.create(new LinkController.Create("https://example.com/b","")).getBody();assertNotEquals(a.code(),b.code());assertEquals("https://example.com/a",app.inspect(a.code()).url());
 }
}
