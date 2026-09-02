package com.tejaswi.portfolio_api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;

@RestController
public class ProjectController {

    public record Project(String title, String badge, String blurb, List<String> tech) {}

    @GetMapping("/api/projects")
    public List<Project> projects() {
        return List.of(
            new Project(
                "Government Policy Simulation Platform",
                "🏆 4th place hackathon winner",
                "Multi-agent AI system analyzing policy impact across 50+ demographic factors, using live data from 15+ government APIs.",
                List.of("LangChain", "Claude AI", "FastAPI", "Next.js", "Mapbox")
            ),
            new Project(
                "Obesity Level Prediction (MS Capstone)",
                "89% accuracy across 7 classes",
                "Deep learning classifier with SHAP explainability and a Streamlit app for real-time predictions from health data.",
                List.of("PyTorch", "SHAP", "Streamlit", "Pandas")
            ),
            new Project(
                "Mission Control Portfolio",
                "the site you're looking at",
                "Full-stack portfolio: React frontend, this Spring Boot API, live metrics, and an AI assistant you can interview.",
                List.of("Java 25", "Spring Boot", "React", "Tailwind", "Docker")
            )
        );
    }
}