import com.fasterxml.jackson.core.StreamReadConstraints;
import com.fasterxml.jackson.core.exc.StreamConstraintsException;
import com.phonepe.sdk.pg.Env;
import com.phonepe.sdk.pg.common.models.response.CallbackResponse;
import com.phonepe.sdk.pg.payments.v2.StandardCheckoutClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class JacksonConstraintsTest {

    private StandardCheckoutClient client;

    @BeforeEach
    void setUp() {
        client = StandardCheckoutClient.getInstance("client", "secret", 1, Env.SANDBOX, false);
        client.getObjectMapper().getFactory().setStreamReadConstraints(
                StreamReadConstraints.builder().maxNameLength(32).build());
    }

    @Test
    void rejectsOversizedCharacterBackedPropertyNamesInCallbacks() {
        Assertions.assertThrows(
                StreamConstraintsException.class,
                () -> validateCallback("{\"" + "a".repeat(33) + "\":1}"));
    }

    @Test
    void acceptsNormalCharacterBackedCallbackJson() {
        CallbackResponse response = validateCallback(
                "{\"event\":\"pg.order.completed\",\"payload\":{\"orderId\":\"order\",\"amount\":10000}}");
        Assertions.assertEquals("pg.order.completed", response.getEvent());
        Assertions.assertEquals("order", response.getPayload().getOrderId());
        Assertions.assertEquals(10000L, response.getPayload().getAmount());
    }

    private CallbackResponse validateCallback(String json) {
        return client.validateCallback(
                "username", "password",
                "bc842c31a9e54efe320d30d948be61291f3ceee4766e36ab25fa65243cd76e0e", json);
    }
}
