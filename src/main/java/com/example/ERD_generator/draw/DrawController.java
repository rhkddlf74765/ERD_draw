//package draw;
//
//import org.springframework.stereotype.Controller;
//import org.springframework.web.bind.annotation.PostMapping;
//import org.springframework.web.bind.annotation.RequestMapping;
//import org.springframework.web.bind.annotation.RequestParam;
//
//@Controller
//@RequestMapping("/draw")
//public class DrawController {
//
//    @PostMapping("/mode")
//    public void changeMode(@RequestParam DrawMode mode){
//        drawContext.setStrategy(drawStrategyFactory.from(mode));
//    }
//
//    @PostMapping("/execute")
//    public void draw(){
//        drawContext.execute();
//    }
//}
