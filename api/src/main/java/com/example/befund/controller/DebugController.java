// src/main/java/com/example/befund/controller/DebugController.java
package com.example.befund.controller;

import io.minio.MinioClient;
import io.minio.StatObjectArgs;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController @RequestMapping("/api/debug")
public class DebugController {
    private final MinioClient minio;
    @Value("${app.minio.bucket}") String bucket;
    public DebugController(MinioClient m){ this.minio = m; }

    @GetMapping("/template-head")
    public ResponseEntity<?> head(@RequestParam String key) throws Exception {
        var stat = minio.statObject(StatObjectArgs.builder().bucket(bucket).object(key).build());
        return ResponseEntity.ok(Map.of("size", stat.size(), "contentType", stat.contentType()));
    }
}
