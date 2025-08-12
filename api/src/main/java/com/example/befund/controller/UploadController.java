
package com.example.befund.controller;

import com.example.befund.model.AudioUploadedEvent;
import com.example.befund.service.KafkaProducerService;
import com.example.befund.service.S3Service;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class UploadController {

    private final S3Service s3;
    private final KafkaProducerService kafka;

    public UploadController(S3Service s3, KafkaProducerService kafka) {
        this.s3 = s3;
        this.kafka = kafka;
    }

    @PostMapping(value = "/audio", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> upload(@RequestParam("file") MultipartFile file,
                                    @RequestParam(value = "language", defaultValue = "de-AT") String language,
                                    @RequestParam(value = "userId", defaultValue = "demo") String userId) throws Exception {
        String ext = StringUtils.getFilenameExtension(file.getOriginalFilename());
        String jobId = UUID.randomUUID().toString();
        String objectName = "audio/" + jobId + "." + (ext == null ? "webm" : ext);
        String s3Uri = s3.put(objectName, file.getInputStream(), file.getSize(), file.getContentType());
        AudioUploadedEvent event = AudioUploadedEvent.builder()
                .jobId(jobId).userId(userId).s3Uri(s3Uri).language(language)
                .durationSec(0.0).createdAt(Instant.now().toString()).build();
        kafka.publishAudioUploaded(event);
        return ResponseEntity.ok().body(event);
    }
}
