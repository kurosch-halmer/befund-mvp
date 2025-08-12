
package com.example.befund.service;

import com.example.befund.model.AudioUploadedEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class KafkaProducerService {
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper mapper = new ObjectMapper();

    public KafkaProducerService(KafkaTemplate<String, String> kafka) {
        this.kafka = kafka;
    }

    public void publishAudioUploaded(AudioUploadedEvent e) {
        try {
            String payload = mapper.writeValueAsString(e);
            kafka.send("audio.uploaded", e.getJobId(), payload);
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }
}
