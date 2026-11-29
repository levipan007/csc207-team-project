package data_access;

import java.io.IOException;
import java.net.http.HttpRequest;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.Flow;

/** Records requests and replays canned responses, so Supabase tests never touch the network. */
final class FakeTransport implements SupabaseClient.Transport {
    final List<HttpRequest> requests = new ArrayList<>();
    final List<String> bodies = new ArrayList<>();
    private final Deque<SupabaseClient.Response> responses = new ArrayDeque<>();
    private IOException failure;

    static SupabaseClient client(FakeTransport transport) {
        return new SupabaseClient(new SupabaseConfig("https://example.supabase.co/", "secret-anon-key"), transport);
    }

    FakeTransport reply(int status, String body) {
        responses.add(new SupabaseClient.Response(status, body));
        return this;
    }

    FakeTransport failWith(IOException exception) {
        failure = exception;
        return this;
    }

    @Override
    public SupabaseClient.Response send(HttpRequest request) throws IOException {
        requests.add(request);
        bodies.add(readBody(request));
        if (failure != null) {
            throw failure;
        }
        if (responses.isEmpty()) {
            throw new AssertionError("Unexpected request: " + request.method() + " " + request.uri());
        }
        return responses.removeFirst();
    }

    private static String readBody(HttpRequest request) {
        if (request.bodyPublisher().isEmpty()) {
            return "";
        }
        final StringBuilder text = new StringBuilder();
        request.bodyPublisher().get().subscribe(new Flow.Subscriber<ByteBuffer>() {
            @Override
            public void onSubscribe(Flow.Subscription subscription) {
                subscription.request(Long.MAX_VALUE);
            }

            @Override
            public void onNext(ByteBuffer item) {
                final byte[] bytes = new byte[item.remaining()];
                item.get(bytes);
                text.append(new String(bytes, StandardCharsets.UTF_8));
            }

            @Override
            public void onError(Throwable throwable) {
                throw new AssertionError(throwable);
            }

            @Override
            public void onComplete() {
            }
        });
        return text.toString();
    }
}
