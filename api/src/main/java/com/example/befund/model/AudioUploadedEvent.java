
package com.example.befund.model;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AudioUploadedEvent {
    private String jobId;
    private String userId;
    private String s3Uri;
    private String language;
    private double durationSec;
    private String createdAt;
}
