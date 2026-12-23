package com.example.render;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class HomeController {
    public record Meal(String category, String name, int price, boolean spicy, String note) {}

    private static final List<Meal> MENU = List.of(
        new Meal("한식", "비빔밥", 8000, true, "고추장에 나물과 반숙 달걀을 쓱쓱 비벼 보세요."),
        new Meal("한식", "콩나물국밥", 8000, false, "맑은 국물과 아삭한 콩나물로 속 편하게 한 그릇."),
        new Meal("한식", "제육볶음", 10000, true, "불향 가득한 제육에 상추 한 장, 밥 한 숟갈이면 끝!"),
        new Meal("한식", "소불고기 정식", 13000, false, "달짝지근한 불고기에 따끈한 밥을 곁들여 보세요."),
        new Meal("중식", "짜장면", 7500, false, "윤기 나는 춘장 소스에 면을 비비고 단무지 한 입!"),
        new Meal("중식", "중화 볶음밥", 8000, false, "고슬고슬한 달걀볶음밥에 짜장 소스를 조금씩 섞어 보세요."),
        new Meal("중식", "해물짬뽕", 11000, true, "쫄깃한 오징어와 얼큰한 국물이 당기는 날에 딱이에요."),
        new Meal("중식", "마파두부덮밥", 9500, true, "부드러운 두부와 알싸한 두반장 소스를 밥에 듬뿍!"),
        new Meal("일식", "유부우동", 7500, false, "국물을 가득 머금은 유부와 통통한 면발을 함께 즐겨요."),
        new Meal("일식", "가츠동", 10000, false, "바삭한 돈가스에 달걀과 간장 소스가 촉촉하게 스며들어요."),
        new Meal("일식", "매운 돈코츠라멘", 12000, true, "진한 돼지 육수에 매운 기름 한 바퀴로 칼칼하게."),
        new Meal("일식", "연어덮밥", 15000, false, "부드러운 연어에 아삭한 양파를 얹어 산뜻하게 먹어요."),
        new Meal("양식", "에그 샌드위치", 6500, false, "폭신한 빵에 달걀을 가득 채워 가볍게 즐기는 점심."),
        new Meal("양식", "치즈버거", 8000, false, "육즙 가득한 패티에 녹아든 치즈와 피클의 조합!"),
        new Meal("양식", "아라비아따", 12000, true, "새콤한 토마토와 매콤한 고추가 어우러지는 파스타예요."),
        new Meal("양식", "버섯 리소토", 14000, false, "버섯 향과 고소한 크림을 한 숟갈씩 천천히 즐겨요."),
        new Meal("분식", "참치김밥", 5000, false, "고소한 참치와 아삭한 채소를 한입에 쏙!"),
        new Meal("분식", "쫄면", 7500, true, "탱탱한 면에 새콤매콤한 양념과 채소를 비벼 보세요."),
        new Meal("분식", "떡볶이와 튀김", 8000, true, "바삭한 튀김을 달콤하고 매콤한 떡볶이 국물에 콕!"),
        new Meal("분식", "잔치국수", 6500, false, "따뜻한 멸치 육수와 소면으로 깔끔하게 한 끼.")
    );

    private final LunchAi ai;
    private static final List<String> MOODS = List.of("든든한 한 끼", "가벼운 점심", "따뜻한 국물", "바쁜 날의 빠른 식사");

    public HomeController(LunchAi ai) { this.ai = ai; }

    @RequestMapping(path = "/", method = {RequestMethod.GET, RequestMethod.POST})
    public String home(@RequestParam(defaultValue = "전체") String category,
                       @RequestParam(defaultValue = "0") int budget,
                       @RequestParam(defaultValue = "false") boolean mild,
                       @RequestParam(defaultValue = "") String previous,
                       @RequestParam(defaultValue = "") String mood,
                       HttpServletRequest request, Model model) {
        var choices = MENU.stream()
            .filter(m -> category.equals("전체") || category.equals(m.category()))
            .filter(m -> budget == 0 || m.price() <= budget)
            .filter(m -> !mild || !m.spicy()).toList();
        var pool = choices.size() < 2 ? choices : choices.stream()
            .filter(m -> !m.name().equals(previous)).toList();
        model.addAttribute("categories", MENU.stream().map(Meal::category).distinct().toList());
        model.addAttribute("category", category);
        model.addAttribute("budget", budget);
        model.addAttribute("mild", mild);
        model.addAttribute("count", choices.size());
        String preference = MOODS.contains(mood) ? mood : MOODS.getFirst();
        model.addAttribute("moods", MOODS);
        model.addAttribute("mood", preference);
        model.addAttribute("enabled", ai.enabled());
        Meal meal = pool.isEmpty() ? null : pool.get(ThreadLocalRandom.current().nextInt(pool.size()));
        if (meal != null && "POST".equals(request.getMethod()) && ai.enabled()) {
            try {
                var pick = ai.recommend(pool.stream().map(Meal::name).toList(), preference);
                if (pick != null) {
                    meal = pool.stream().filter(m -> m.name().equals(pick.menu())).findFirst().orElseThrow();
                    model.addAttribute("reason", pick.reason());
                } else {
                    model.addAttribute("notice", "AI 요청이 많아 일반 추천을 보여드려요. 10초 후 다시 시도해 주세요.");
                }
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                model.addAttribute("notice", "AI 연결이 중단되어 일반 추천을 보여드려요.");
            } catch (java.io.IOException | RuntimeException ex) {
                model.addAttribute("notice", "AI 응답을 받지 못해 일반 추천을 보여드려요.");
            }
        }
        model.addAttribute("meal", meal);
        return "home";
    }
}
