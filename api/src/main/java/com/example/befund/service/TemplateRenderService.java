package com.example.befund.service;

import io.minio.GetObjectArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.http.Method;
import jakarta.xml.bind.JAXBElement;
import org.docx4j.openpackaging.exceptions.Docx4JException;
import org.docx4j.openpackaging.packages.WordprocessingMLPackage;
import org.docx4j.wml.ContentAccessor;
import org.docx4j.wml.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.*;
import java.util.*;

@Service
public class TemplateRenderService {

    private static final Logger log = LoggerFactory.getLogger(TemplateRenderService.class);

    private final MinioClient minio;
    private final String bucket;
    private final String publicUrl;

    public TemplateRenderService(
            MinioClient minio,
            @Value("${app.minio.bucket}") String bucket,
            @Value("${app.minio.publicUrl:}") String publicUrl
    ) {
        this.minio = minio;
        this.bucket = bucket;
        this.publicUrl = publicUrl;
    }

    public String renderToDocx(String templateObjectKey, Map<String, String> values) {
        File tmpIn = null, tmpOut = null;
        try {
            // 1) Template aus MinIO laden
            var stream = minio.getObject(GetObjectArgs.builder()
                    .bucket(bucket).object(templateObjectKey).build());
            tmpIn = File.createTempFile("tpl-", ".docx");
            try (OutputStream os = new FileOutputStream(tmpIn)) {
                stream.transferTo(os);
            }

            // 2) DOCX laden und Platzhalter ersetzen
            WordprocessingMLPackage pkg = WordprocessingMLPackage.load(tmpIn);
            replaceVariables(pkg, values);

            // 3) Ergebnis speichern
            tmpOut = File.createTempFile("out-", ".docx");
            pkg.save(tmpOut);

            // 4) Zurück in MinIO laden
            String outKey = "exports/" + UUID.randomUUID() + ".docx";
            try (InputStream is = new FileInputStream(tmpOut)) {
                minio.putObject(PutObjectArgs.builder()
                        .bucket(bucket)
                        .object(outKey)
                        .stream(is, tmpOut.length(), -1)
                        .contentType("application/vnd.openxmlformats-officedocument.wordprocessingml.document")
                        .build());
            }

            // 5) Presigned URL erzeugen (und ggf. Host umschreiben)
            String url = minio.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                    .method(Method.GET).bucket(bucket).object(outKey)
                    .expiry(60 * 60 * 24) // 24h
                    .build());
            if (publicUrl != null && !publicUrl.isBlank()) {
                url = url.replace("http://minio:9000", publicUrl)
                        .replace("https://minio:9000", publicUrl);
            }
            return url;

        } catch (Exception e) {
            log.error("Render failed for template '{}': {}", templateObjectKey, e.toString(), e);
            throw new RuntimeException("Render failed: " + e.getMessage(), e);
        } finally {
            if (tmpIn != null) tmpIn.delete();
            if (tmpOut != null) tmpOut.delete();
        }
    }

    /** Ersetzt {platzhalter} in allen Textknoten. */
    private static void replaceVariables(WordprocessingMLPackage wml, Map<String, String> mappings)
            throws Docx4JException {
        List<Text> texts = new ArrayList<>();
        collectTexts(wml.getMainDocumentPart().getJaxbElement(), texts);
        for (Text t : texts) {
            String val = t.getValue();
            if (val == null) continue;
            for (Map.Entry<String, String> e : mappings.entrySet()) {
                String placeholder = "{" + e.getKey() + "}";
                if (val.contains(placeholder)) {
                    val = val.replace(placeholder, Optional.ofNullable(e.getValue()).orElse(""));
                }
            }
            t.setValue(val);
        }
    }

    /** Traversiert sicher den JAXB-Baum, sammelt alle Text-Knoten (ohne riskante Casts). */
    private static void collectTexts(Object obj, List<Text> acc) {
        if (obj == null) return;

        if (obj.getClass().equals(JAXBElement.class)) {
            obj = ((JAXBElement<?>) obj).getValue();
        }

        if (obj instanceof Text) {
            acc.add((Text) obj);
            return;
        }

        if (obj instanceof ContentAccessor) {
            for (Object child : ((ContentAccessor) obj).getContent()) {
                collectTexts(child, acc);
            }
        }
    }
}
