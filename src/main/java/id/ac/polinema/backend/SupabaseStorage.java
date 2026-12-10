package id.ac.polinema.backend;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;

/**
 * Helper untuk mengunggah file gambar inventaris ke Supabase Storage.
 */
public final class SupabaseStorage {

    public static final String SUPABASE_URL = "https://ubvtokbytiqfzdedbqbx.supabase.co";
    public static final String SUPABASE_PUBLISHABLE_KEY = "sb_publishable_PKYjX3LunjjrOZ08RhsV2g_MO2gJPg8";
    public static final String BUCKET = "inventaris";

    private static final long MAX_FILE_SIZE = 2L * 1024L * 1024L;
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(15);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(30);

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(CONNECT_TIMEOUT)
            .build();

    private SupabaseStorage() {
    }

    /**
     * Mengembalikan URL publik untuk nama objek pada bucket inventaris.
     */
    public static String publicUrl(String namaObjek) {
        return SUPABASE_URL + "/storage/v1/object/public/" + BUCKET + "/" + namaObjek;
    }

    /**
     * Mengunggah file gambar (JPG/JPEG/PNG, maks 2 MB) ke bucket inventaris
     * dengan nama objek UUID acak dan mengembalikan URL publiknya.
     */
    public static String upload(File file) throws IOException {
        if (file == null || !file.isFile()) {
            throw new IOException("File gambar tidak ditemukan.");
        }
        String ext = ambilEkstensi(file.getName());
        if (tentukanContentType(ext) == null) {
            throw new IOException("Format gambar harus JPG, JPEG, atau PNG.");
        }
        return upload(file, UUID.randomUUID() + "." + ext);
    }

    /**
     * Mengunggah file gambar (JPG/JPEG/PNG, maks 2 MB) ke bucket inventaris
     * menggunakan nama objek tertentu dan mengembalikan URL publiknya.
     */
    public static String upload(File file, String namaObjek) throws IOException {
        if (file == null || !file.isFile()) {
            throw new IOException("File gambar tidak ditemukan.");
        }

        if (namaObjek == null || namaObjek.isBlank() || namaObjek.contains("/") || namaObjek.contains("\\")) {
            throw new IOException("Nama objek storage tidak valid.");
        }

        String ext = ambilEkstensi(file.getName());
        String contentType = tentukanContentType(ext);
        if (contentType == null) {
            throw new IOException("Format gambar harus JPG, JPEG, atau PNG.");
        }

        if (file.length() > MAX_FILE_SIZE) {
            throw new IOException("Ukuran gambar maksimal 2 MB.");
        }

        if (SUPABASE_PUBLISHABLE_KEY == null
                || SUPABASE_PUBLISHABLE_KEY.isBlank()
                || "ISI_DI_SINI".equals(SUPABASE_PUBLISHABLE_KEY.trim())) {
            throw new IOException("SUPABASE_PUBLISHABLE_KEY di backend/SupabaseStorage.java belum diisi.");
        }

        String endpoint = SUPABASE_URL + "/storage/v1/object/" + BUCKET + "/" + namaObjek;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(REQUEST_TIMEOUT)
                .header("apikey", SUPABASE_PUBLISHABLE_KEY.trim())
                .header("Content-Type", contentType)
                .header("x-upsert", "false")
                .POST(HttpRequest.BodyPublishers.ofFile(file.toPath()))
                .build();

        HttpResponse<String> response;
        try {
            response = HTTP_CLIENT.send(
                    request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (HttpTimeoutException e) {
            throw new IOException("Waktu tunggu upload gambar habis (timeout). Periksa koneksi internet Anda.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Proses upload gambar dibatalkan.", e);
        } catch (IOException e) {
            throw new IOException("Gagal terhubung ke Supabase Storage. Periksa koneksi internet Anda.", e);
        }

        int status = response.statusCode();
        if (status >= 200 && status < 300) {
            return publicUrl(namaObjek);
        }
        throw new IOException(buatPesanErrorHttp(status, response.body()));
    }

    private static String ambilEkstensi(String namaFile) {
        if (namaFile == null) {
            return "";
        }
        int titik = namaFile.lastIndexOf('.');
        return titik < 0 ? "" : namaFile.substring(titik + 1).toLowerCase();
    }

    private static String tentukanContentType(String ext) {
        return switch (ext) {
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            default -> null;
        };
    }

    private static String buatPesanErrorHttp(int status, String body) {
        String ringkas = (body == null || body.isBlank()) ? "" : " (" + body.trim() + ")";
        return switch (status) {
            case 401, 403 -> "Akses upload ditolak (HTTP " + status
                    + "). Periksa SUPABASE_PUBLISHABLE_KEY dan policy bucket." + ringkas;
            case 409 -> "Nama file bentrok di Supabase Storage (HTTP 409)." + ringkas;
            case 413 -> "Ukuran file melebihi batas maksimal 2 MB di server (HTTP 413)." + ringkas;
            case 415 -> "Tipe file gambar tidak didukung oleh bucket (HTTP 415)." + ringkas;
            default -> "Server Supabase Storage mengembalikan HTTP " + status + "." + ringkas;
        };
    }
}
