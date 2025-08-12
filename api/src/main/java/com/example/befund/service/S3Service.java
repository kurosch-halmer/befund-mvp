
package com.example.befund.service;

import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.BucketExistsArgs;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.io.InputStream;

@Service
public class S3Service {
    private final MinioClient client;
    private final String bucket;

    public S3Service(MinioClient client, @Value("${app.minio.bucket}") String bucket) {
        this.client = client;
        this.bucket = bucket;
        try {
            boolean exists = client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
            if (!exists) client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public String put(String objectName, InputStream is, long size, String contentType) {
        try {
            client.putObject(
                PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectName)
                    .stream(is, size, -1)
                    .contentType(contentType == null ? "application/octet-stream" : contentType)
                    .build()
            );
            return "s3://" + bucket + "/" + objectName;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
