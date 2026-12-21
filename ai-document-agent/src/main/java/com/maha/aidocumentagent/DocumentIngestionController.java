package com.maha.aidocumentagent;

import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/documents")
public class DocumentIngestionController {

    private final VectorStore vectorStore;

    public DocumentIngestionController(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @PostMapping("/upload")
    public ResponseEntity<?> uploadPdf(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "File is empty"));
        }

        try {
            Resource pdfResource = new InputStreamResource(file.getInputStream());
            PagePdfDocumentReader reader = new PagePdfDocumentReader(pdfResource);
            List<Document> rawDocs = reader.get();

            String filename = file.getOriginalFilename() != null ? file.getOriginalFilename() : "uploaded.pdf";
            String uploadedAt = Instant.now().toString();

            rawDocs.forEach(doc -> {
                doc.getMetadata().put("filename", filename);
                doc.getMetadata().put("uploadedAt", uploadedAt);
            });

            TokenTextSplitter splitter = TokenTextSplitter.builder().build();
            List<Document> chunks = splitter.apply(rawDocs);
            vectorStore.add(chunks);

            return ResponseEntity.ok(Map.of(
                    "status", "success",
                    "filename", filename,
                    "pages", rawDocs.size(),
                    "chunksStored", chunks.size()
            ));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of(
                    "error", "Failed to process PDF: " + e.getMessage()
            ));
        }
    }
}