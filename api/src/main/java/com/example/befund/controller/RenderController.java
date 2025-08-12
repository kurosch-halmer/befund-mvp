
package com.example.befund.controller;

import com.example.befund.service.TemplateRenderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.constraints.NotBlank;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class RenderController {

    private final TemplateRenderService renderer;

    public RenderController(TemplateRenderService renderer) {
        this.renderer = renderer;
    }

    public static class RenderRequest {
        @NotBlank
        public String templateKey;
        public Map<String, String> data;
    }

    @PostMapping("/render")
    public ResponseEntity<?> render(@RequestBody RenderRequest req) {
        if (req.data == null) req.data = new HashMap<>();
        String url = renderer.renderToDocx(req.templateKey, req.data);
        return ResponseEntity.ok(Map.of("url", url));
    }
}
