/*
 *  Copyright (c) 2025 Original Author(s), PhonePe India Pvt. Ltd.
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *  http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
package paymentInstrumentTests;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.ImmutableMap;
import com.phonepe.sdk.pg.Env;
import com.phonepe.sdk.pg.common.tokenhandler.OAuthResponse;
import com.phonepe.sdk.pg.common.tokenhandler.TokenConstants;
import com.phonepe.sdk.pg.payments.v2.CustomCheckoutClient;
import com.phonepe.sdk.pg.payments.v2.StandardCheckoutClient;
import com.phonepe.sdk.pg.subscription.v2.SubscriptionClient;
import java.time.Instant;
import lombok.SneakyThrows;
import okhttp3.FormBody;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import testsupport.HttpTestServer;
import testsupport.HttpTestServer.ResponseSpec;

/**
 * Base class for instrument mapping tests. Starts an HTTP server, stubs the OAuth token endpoint
 * and creates the Standard Checkout, Custom Checkout and Subscription clients.
 */
abstract class PaymentInstrumentBaseSetup {

    protected static final int HTTP_PORT = 30419;

    protected final ObjectMapper mapper = new ObjectMapper();

    protected final HttpTestServer httpServer = new HttpTestServer(HTTP_PORT);

    protected StandardCheckoutClient standardCheckoutClient;
    protected CustomCheckoutClient customCheckoutClient;
    protected SubscriptionClient subscriptionClient;

    protected final String clientId = "CLIENTID";
    protected final String clientSecret = "CLIENTSECRET";
    protected final Integer clientVersion = 1;
    protected final Env env = Env.TEST;
    protected final String merchantOrderId = "Merchant121";
    protected final long amount = 100L;

    @SneakyThrows
    @BeforeEach
    void setUp() {
        httpServer.start();
        stubOAuthToken();
        standardCheckoutClient =
                StandardCheckoutClient.getInstance(clientId, clientSecret, clientVersion, env);
        customCheckoutClient =
                CustomCheckoutClient.getInstance(clientId, clientSecret, clientVersion, env);
        subscriptionClient =
                SubscriptionClient.getInstance(clientId, clientSecret, clientVersion, env);
    }

    @SneakyThrows
    @AfterEach
    void tearDown() {
        try {
            Assertions.assertEquals(
                    0,
                    httpServer.unmatchedRequests().size(),
                    () -> httpServer.unmatchedRequests().toString());
        } finally {
            httpServer.close();
        }
    }

    @SneakyThrows
    protected void addStubForGetRequest(String urlPath, int status, Object response) {
        httpServer.stub(
                "GET",
                urlPath,
                ImmutableMap.of(),
                null,
                ImmutableMap.of(),
                new ResponseSpec(status, ImmutableMap.of(), serialize(response)));
    }

    private void stubOAuthToken() {
        OAuthResponse oAuthResponse =
                OAuthResponse.builder()
                        .accessToken("accessToken")
                        .encryptedAccessToken("encryptedAccessToken")
                        .expiresAt(Instant.now().getEpochSecond() + 500)
                        .expiresIn(2432)
                        .issuedAt(Instant.now().getEpochSecond())
                        .refreshToken("refreshToken")
                        .tokenType("O-Bearer")
                        .sessionExpiresAt(234543534)
                        .build();
        FormBody formBody =
                new FormBody.Builder()
                        .add("client_id", clientId)
                        .add("client_secret", clientSecret)
                        .add("grant_type", "client_credentials")
                        .add("client_version", String.valueOf(clientVersion))
                        .build();

        httpServer.stub(
                "POST",
                TokenConstants.OAUTH_GET_TOKEN,
                ImmutableMap.of(
                        "Content-Type", "application/x-www-form-urlencoded",
                        "accept", "application/json"),
                formDataToString(formBody),
                ImmutableMap.of(),
                new ResponseSpec(200, ImmutableMap.of(), serialize(oAuthResponse)));
    }

    @SneakyThrows
    private String serialize(Object value) {
        return value instanceof String ? (String) value : mapper.writeValueAsString(value);
    }

    private static String formDataToString(FormBody formBody) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < formBody.size(); i++) {
            if (i > 0) {
                sb.append("&");
            }
            sb.append(formBody.encodedName(i)).append("=").append(formBody.encodedValue(i));
        }
        return sb.toString();
    }
}
