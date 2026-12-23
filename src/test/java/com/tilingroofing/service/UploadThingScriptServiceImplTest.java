package com.tilingroofing.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tilingroofing.api.dto.response.UploadThingDeleteResponse;
import com.tilingroofing.api.dto.response.UploadThingUploadResponse;
import com.tilingroofing.common.exception.FileStorageException;
import com.tilingroofing.config.UploadThingCredentials;
import com.tilingroofing.domain.entity.BookingFile;
import com.tilingroofing.domain.repository.BookingFileRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSession;
import java.net.Authenticator;
import java.net.CookieHandler;
import java.net.ProxySelector;
import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UploadThingScriptServiceImplTest {

    private static final String API_KEY = "sk_live_test";
    private static final String APP_ID = "mj2duw9tdo";

    private final FakeHttpClient httpClient = new FakeHttpClient();
    private final BookingFileRepository bookingFileRepository = mock(BookingFileRepository.class);
    private UploadThingScriptServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new UploadThingScriptServiceImpl(
                httpClient,
                new ObjectMapper(),
                new UploadThingCredentials(API_KEY, APP_ID, "sea1"),
                bookingFileRepository);
    }

    private void respond(int status, String body) {
        httpClient.status = status;
        httpClient.body = body;
    }

    private HttpRequest sentRequest() {
        assertThat(httpClient.requests).hasSize(1);
        return httpClient.requests.get(0);
    }

    private MockMultipartFile image() {
        return new MockMultipartFile("file", "roof photo.png", "image/png", new byte[]{1, 2, 3, 4});
    }

    @Test
    void uploadSendsSignedPutToRegionIngestAndReturnsUfsUrl() throws Exception {
        respond(200, "{\"ufsUrl\":\"https://mj2duw9tdo.ufs.sh/f/abc\",\"url\":\"https://utfs.io/f/abc\"}");

        UploadThingUploadResponse response = service.uploadFile(image(), "booking-files", "image");

        HttpRequest request = sentRequest();
        String uri = request.uri().toString();
        assertThat(request.method()).isEqualTo("PUT");
        assertThat(request.headers().firstValue("Content-Type")).hasValueSatisfying(
                value -> assertThat(value).startsWith("multipart/form-data; boundary="));
        assertThat(uri).startsWith("https://sea1.ingest.uploadthing.com/BgASbCYvfENu");
        assertThat(uri).contains("x-ut-identifier=mj2duw9tdo", "x-ut-file-name=roof+photo.png",
                "x-ut-file-size=4", "x-ut-file-type=image%2Fpng");

        int signatureAt = uri.indexOf("&signature=");
        String signature = URLDecoder.decode(uri.substring(signatureAt + "&signature=".length()), StandardCharsets.UTF_8);
        assertThat(signature).isEqualTo("hmac-sha256=" + hmac(uri.substring(0, signatureAt)));

        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getUrl()).isEqualTo("https://mj2duw9tdo.ufs.sh/f/abc");
        assertThat(response.getFileKey()).isEqualTo(request.uri().getPath().substring(1));
        assertThat(response.getFileName()).isEqualTo("roof photo.png");
        assertThat(response.getFileSize()).isEqualTo(4L);
        assertThat(response.getField()).isEqualTo("booking-files");
    }

    @Test
    void uploadFallsBackToLegacyUrlWhenUfsUrlMissing() {
        respond(200, "{\"url\":\"https://utfs.io/f/abc\"}");

        UploadThingUploadResponse response = service.uploadFile(image(), "content", "image");

        assertThat(response.getUrl()).isEqualTo("https://utfs.io/f/abc");
    }

    @Test
    void uploadInfersPdfTypeWhenFileTypeBlank() {
        respond(200, "{\"ufsUrl\":\"https://x.ufs.sh/f/doc\"}");
        MockMultipartFile pdf = new MockMultipartFile("file", "quote.pdf", "application/pdf", new byte[]{9});

        UploadThingUploadResponse response = service.uploadFile(pdf, "content", " ");

        assertThat(response.getFileType()).isEqualTo("pdf");
        assertThat(sentRequest().uri().toString()).contains("x-ut-file-type=application%2Fpdf");
    }

    @Test
    void uploadRejectedByUploadThingThrows() {
        respond(403, "{\"error\":\"Invalid signature\"}");

        assertThatThrownBy(() -> service.uploadFile(image(), "content", "image"))
                .isInstanceOf(FileStorageException.class)
                .hasMessageContaining("HTTP 403");
    }

    @Test
    void uploadResponseWithoutUrlThrows() {
        respond(200, "{}");

        assertThatThrownBy(() -> service.uploadFile(image(), "content", "image"))
                .isInstanceOf(FileStorageException.class)
                .hasMessageContaining("no URL returned");
    }

    @Test
    void emptyFileIsRejectedWithoutCallingUploadThing() {
        MockMultipartFile empty = new MockMultipartFile("file", "a.png", "image/png", new byte[0]);

        assertThatThrownBy(() -> service.uploadFile(empty, "content", "image"))
                .isInstanceOf(FileStorageException.class);
        assertThat(httpClient.requests).isEmpty();
    }

    @Test
    void unsupportedTypeIsRejectedWithoutCallingUploadThing() {
        MockMultipartFile text = new MockMultipartFile("file", "a.txt", "text/plain", new byte[]{1});

        assertThatThrownBy(() -> service.uploadFile(text, "content", null))
                .isInstanceOf(FileStorageException.class)
                .hasMessageContaining("Only images and PDFs");
        assertThat(httpClient.requests).isEmpty();
    }

    @Test
    void deletePostsKeysWithApiKeyAndRemovesBookingFileRecords() {
        respond(200, "{\"success\":true,\"deletedCount\":2}");
        BookingFile record = BookingFile.builder().filename("key1").build();
        when(bookingFileRepository.findByFilename("key1")).thenReturn(List.of(record));
        when(bookingFileRepository.findByFilename("key2")).thenReturn(List.of());

        UploadThingDeleteResponse response = service.deleteFiles(List.of("key1", "key2"));

        HttpRequest request = sentRequest();
        assertThat(request.method()).isEqualTo("POST");
        assertThat(request.uri().toString()).isEqualTo("https://api.uploadthing.com/v6/deleteFiles");
        assertThat(request.headers().firstValue("x-uploadthing-api-key")).hasValue(API_KEY);
        assertThat(response.isSuccess()).isTrue();
        assertThat(response.getDeletedFiles()).containsExactly("key1", "key2");
        verify(bookingFileRepository).deleteAll(List.of(record));
    }

    @Test
    void failedDeleteThrowsAndKeepsBookingFileRecords() {
        respond(401, "{\"error\":\"Invalid API key\"}");

        assertThatThrownBy(() -> service.deleteFiles(List.of("key1")))
                .isInstanceOf(FileStorageException.class)
                .hasMessageContaining("HTTP 401");
        verify(bookingFileRepository, never()).findByFilename(anyString());
        verify(bookingFileRepository, never()).deleteAll(anyList());
    }

    @Test
    void deleteReportingSuccessFalseThrowsAndKeepsRecords() {
        respond(200, "{\"success\":false}");

        assertThatThrownBy(() -> service.deleteFiles(List.of("key1")))
                .isInstanceOf(FileStorageException.class);
        verify(bookingFileRepository, never()).deleteAll(anyList());
    }

    @Test
    void emptyKeyListIsRejectedWithoutCallingUploadThing() {
        assertThatThrownBy(() -> service.deleteFiles(List.of()))
                .isInstanceOf(FileStorageException.class);
        assertThat(httpClient.requests).isEmpty();
    }

    private static String hmac(String payload) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(API_KEY.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
    }

    private static final class FakeHttpClient extends HttpClient {
        private final List<HttpRequest> requests = new ArrayList<>();
        private int status;
        private String body;

        @Override
        @SuppressWarnings("unchecked")
        public <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> handler) {
            requests.add(request);
            return (HttpResponse<T>) new CannedResponse(request, status, body);
        }

        @Override
        public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest request, HttpResponse.BodyHandler<T> handler) {
            throw new UnsupportedOperationException();
        }

        @Override
        public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest request, HttpResponse.BodyHandler<T> handler,
                                                                HttpResponse.PushPromiseHandler<T> pushPromiseHandler) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<CookieHandler> cookieHandler() {
            return Optional.empty();
        }

        @Override
        public Optional<Duration> connectTimeout() {
            return Optional.empty();
        }

        @Override
        public Redirect followRedirects() {
            return Redirect.NEVER;
        }

        @Override
        public Optional<ProxySelector> proxy() {
            return Optional.empty();
        }

        @Override
        public SSLContext sslContext() {
            return null;
        }

        @Override
        public SSLParameters sslParameters() {
            return null;
        }

        @Override
        public Optional<Authenticator> authenticator() {
            return Optional.empty();
        }

        @Override
        public Version version() {
            return Version.HTTP_1_1;
        }

        @Override
        public Optional<Executor> executor() {
            return Optional.empty();
        }
    }

    private record CannedResponse(HttpRequest request, int statusCode, String body) implements HttpResponse<String> {

        @Override
        public Optional<HttpResponse<String>> previousResponse() {
            return Optional.empty();
        }

        @Override
        public HttpHeaders headers() {
            return HttpHeaders.of(java.util.Map.of(), (name, value) -> true);
        }

        @Override
        public Optional<SSLSession> sslSession() {
            return Optional.empty();
        }

        @Override
        public URI uri() {
            return request.uri();
        }

        @Override
        public HttpClient.Version version() {
            return HttpClient.Version.HTTP_1_1;
        }
    }
}
