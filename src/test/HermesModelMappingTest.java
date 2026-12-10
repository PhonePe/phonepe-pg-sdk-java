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
import com.fasterxml.jackson.databind.JsonNode;
import com.phonepe.sdk.pg.common.models.request.PgPaymentRequest;
import com.phonepe.sdk.pg.common.models.request.instruments.CardPaymentV2Instrument;
import com.phonepe.sdk.pg.common.models.response.CallbackResponse;
import com.phonepe.sdk.pg.common.models.response.InstrumentCombo;
import com.phonepe.sdk.pg.common.models.response.OrderStatusResponse;
import com.phonepe.sdk.pg.common.models.response.PaymentDetail;
import com.phonepe.sdk.pg.common.models.response.PaymentRefundDetail;
import com.phonepe.sdk.pg.common.models.response.RefundStatusResponse;
import com.phonepe.sdk.pg.payments.v2.customcheckout.CustomCheckoutConstants;
import com.phonepe.sdk.pg.payments.v2.standardcheckout.StandardCheckoutConstants;
import com.phonepe.sdk.pg.subscription.v2.SubscriptionConstants;
import com.phonepe.sdk.pg.subscription.v2.models.request.AuthWorkflowType;
import com.phonepe.sdk.pg.subscription.v2.models.request.Frequency;
import com.phonepe.sdk.pg.subscription.v2.models.response.SubscriptionSetupPaymentFlowResponse;
import com.phonepe.sdk.pg.subscription.v2.models.response.SubscriptionStatusResponseV2;
import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import testsupport.HttpTestServer;

public class HermesModelMappingTest extends BaseSetupWithOAuth {

    private static final String AUTHORIZATION =
            "bc842c31a9e54efe320d30d948be61291f3ceee4766e36ab25fa65243cd76e0e";

    private static final String SPLIT_INSTRUMENTS = """
            [
              {"amount":100,"instrument":{"type":"CORPORATE_NET_BANKING","bankId":"TESTBANK",
                "bankName":"Test Bank","brn":"brn","arn":"arn","futureField":"ignored"},
                "rail":{"type":"PG","authorizationCode":"auth"}},
              {"amount":100,"instrument":{"type":"CREDIT_LINE","ifsc":"TEST0000001",
                "accountHolderName":"Test Holder","bankId":"TESTBANK","maskedAccountNumber":"XXXX1234",
                "providerAccountType":"CREDIT_LINE","futureField":"ignored"},
                "rail":{"type":"UPI","utr":"upi-utr"}},
              {"amount":100,"instrument":{"type":"ACCOUNT","maskedAccountNumber":"XXXX5678"},
                "rail":{"type":"NACH","utr":"nach-utr","futureField":"ignored"}}
            ]
            """;

    private static final String PAYMENT_DETAILS = """
            {"paymentDetails":[{"paymentMode":"CORPORATE_NET_BANKING","splitInstruments":%s}]}
            """.formatted(SPLIT_INSTRUMENTS);

    @Test
    void serializesSaveCardUsingHermesWireNameWithoutChangingBuilderApi() {
        for (boolean saveCard : List.of(true, false)) {
            CardPaymentV2Instrument instrument =
                    CardPaymentV2Instrument.builder().savedCard(saveCard).build();
            JsonNode json = customCheckoutClient.getObjectMapper().valueToTree(instrument);

            Assertions.assertEquals(saveCard, json.path("saveCard").booleanValue());
            Assertions.assertTrue(json.has("saveCard"));
            Assertions.assertFalse(json.has("savedCard"));
            Assertions.assertEquals(saveCard, instrument.isSavedCard());
        }
    }

    @Test
    void sendsMerchantUserIdOnlyAtRequestRootForCardTokenAndNetBanking() throws Exception {
        httpServer.stub("POST", CustomCheckoutConstants.PAY_API,
                HttpTestServer.response(200, "{\"state\":\"PENDING\"}"));

        for (String userId : new String[] {"merchant-user", null}) {
            for (PgPaymentRequest request : List.of(
                    PgPaymentRequest.CardPayRequestBuilder().merchantOrderId(merchantOrderId)
                            .merchantUserId(userId).amount(amount).build(),
                    PgPaymentRequest.TokenPayRequestBuilder().merchantOrderId(merchantOrderId)
                            .merchantUserId(userId).amount(amount).build(),
                    PgPaymentRequest.NetBankingPayRequestBuilder().merchantOrderId(merchantOrderId)
                            .merchantUserId(userId).amount(amount).build())) {
                customCheckoutClient.pay(request);
                var requests = httpServer.requestsFor("POST", CustomCheckoutConstants.PAY_API);
                JsonNode body = customCheckoutClient.getObjectMapper().readTree(
                        requests.get(requests.size() - 1).getBody().clone().readUtf8());

                if (userId == null) {
                    Assertions.assertFalse(body.has("merchantUserId"));
                } else {
                    Assertions.assertEquals(userId, body.path("merchantUserId").textValue());
                }
                Assertions.assertFalse(body.path("paymentFlow").path("paymentMode").has("merchantUserId"));
                Assertions.assertEquals(amount, body.path("amount").longValue());
                Assertions.assertEquals(merchantOrderId, body.path("merchantOrderId").textValue());
            }
        }
    }

    @Test
    void mapsNewInstrumentAndRailSubtypesInOrderStatusAcrossClients() {
        for (String endpoint : List.of(StandardCheckoutConstants.ORDER_STATUS_API,
                CustomCheckoutConstants.ORDER_STATUS_API, SubscriptionConstants.ORDER_STATUS_API)) {
            addStubForGetRequest(String.format(endpoint, merchantOrderId), 200, PAYMENT_DETAILS);
        }
        for (OrderStatusResponse response : List.of(
                standardCheckoutClient.getOrderStatus(merchantOrderId),
                customCheckoutClient.getOrderStatus(merchantOrderId),
                subscriptionClient.getOrderStatus(merchantOrderId))) {
            assertSplitInstruments(response.getPaymentDetails().get(0).getSplitInstruments());
        }
    }

    @Test
    void mapsNewInstrumentAndRailSubtypesInRefundStatusAcrossClients() {
        addStubForGetRequest(String.format(StandardCheckoutConstants.REFUND_STATUS_API, "refund"),
                200, PAYMENT_DETAILS);
        for (RefundStatusResponse response : List.of(
                standardCheckoutClient.getRefundStatus("refund"),
                customCheckoutClient.getRefundStatus("refund"),
                subscriptionClient.getRefundStatus("refund"))) {
            PaymentRefundDetail detail = response.getPaymentDetails().get(0);
            assertSplitInstruments(detail.getSplitInstruments());
        }
    }

    @Test
    void mapsNewInstrumentAndRailSubtypesInAuthenticatedCallbacksAcrossClients() {
        String body = "{\"event\":\"checkout.order.completed\",\"payload\":" + PAYMENT_DETAILS + "}";
        for (CallbackResponse response : List.of(
                standardCheckoutClient.validateCallback("username", "password", AUTHORIZATION, body),
                customCheckoutClient.validateCallback("username", "password", AUTHORIZATION, body),
                subscriptionClient.validateCallback("username", "password", AUTHORIZATION, body))) {
            PaymentDetail detail = response.getPayload().getPaymentDetails().get(0);
            assertSplitInstruments(detail.getSplitInstruments());
        }
    }

    @Test
    void mapsZeroAuthAndOneTimeFrequencyInSubscriptionStatusAndCallbackFlows() {
        String values = "\"authWorkflowType\":\"ZERO\",\"frequency\":\"ONETIME\"";
        String status = "{" + values + "}";
        addStubForGetRequest(String.format(SubscriptionConstants.SUBSCRIPTION_STATUS_API, "subscription"),
                200, status);
        SubscriptionStatusResponseV2 response = subscriptionClient.getSubscriptionStatus("subscription");
        Assertions.assertEquals("ZERO", response.getAuthWorkflowType().name());
        Assertions.assertEquals("ONETIME", response.getFrequency().name());

        String body = "{\"event\":\"subscription.setup.order.completed\",\"payload\":{"
                + values + ",\"paymentFlow\":{\"type\":\"SUBSCRIPTION_SETUP\"," + values + "}}}";
        CallbackResponse callback =
                subscriptionClient.validateCallback("username", "password", AUTHORIZATION, body);
        Assertions.assertEquals("ZERO", callback.getPayload().getAuthWorkflowType().name());
        Assertions.assertEquals("ONETIME", callback.getPayload().getFrequency().name());
        SubscriptionSetupPaymentFlowResponse flow =
                (SubscriptionSetupPaymentFlowResponse) callback.getPayload().getPaymentFlow();
        Assertions.assertEquals("ZERO", flow.getAuthWorkflowType().name());
        Assertions.assertEquals("ONETIME", flow.getFrequency().name());
    }

    @Test
    void serializesZeroAuthAndOneTimeFrequencyInSubscriptionSetupRequests() {
        PgPaymentRequest request = PgPaymentRequest.SubscriptionSetupUpiIntentBuilder()
                .merchantOrderId(merchantOrderId)
                .authWorkflowType(AuthWorkflowType.valueOf("ZERO"))
                .frequency(Frequency.valueOf("ONETIME"))
                .build();
        JsonNode flow = subscriptionClient.getObjectMapper().valueToTree(request).path("paymentFlow");

        Assertions.assertEquals("ZERO", flow.path("authWorkflowType").textValue());
        Assertions.assertEquals("ONETIME", flow.path("frequency").textValue());
    }

    private void assertSplitInstruments(List<InstrumentCombo> combos) {
        Assertions.assertEquals(3, combos.size());
        Assertions.assertEquals("CorporateNetBankingPaymentInstrumentV2",
                combos.get(0).getInstrument().getClass().getSimpleName());
        JsonNode corporate = standardCheckoutClient.getObjectMapper().valueToTree(combos.get(0).getInstrument());
        Assertions.assertEquals("CORPORATE_NET_BANKING", corporate.path("type").textValue());
        Assertions.assertEquals("TESTBANK", corporate.path("bankId").textValue());
        Assertions.assertEquals("Test Bank", corporate.path("bankName").textValue());
        Assertions.assertEquals("brn", corporate.path("brn").textValue());
        Assertions.assertEquals("arn", corporate.path("arn").textValue());
        Assertions.assertFalse(corporate.has("futureField"));

        Assertions.assertEquals("CreditLinePaymentInstrumentV2",
                combos.get(1).getInstrument().getClass().getSimpleName());
        JsonNode creditLine = standardCheckoutClient.getObjectMapper().valueToTree(combos.get(1).getInstrument());
        Assertions.assertEquals("CREDIT_LINE", creditLine.path("type").textValue());
        Assertions.assertEquals("TEST0000001", creditLine.path("ifsc").textValue());
        Assertions.assertEquals("Test Holder", creditLine.path("accountHolderName").textValue());
        Assertions.assertEquals("TESTBANK", creditLine.path("bankId").textValue());
        Assertions.assertEquals("XXXX1234", creditLine.path("maskedAccountNumber").textValue());
        Assertions.assertEquals("CREDIT_LINE", creditLine.path("providerAccountType").textValue());
        Assertions.assertFalse(creditLine.has("futureField"));

        Assertions.assertEquals("EnachPaymentRail", combos.get(2).getRail().getClass().getSimpleName());
        JsonNode nach = standardCheckoutClient.getObjectMapper().valueToTree(combos.get(2).getRail());
        Assertions.assertEquals("NACH", nach.path("type").textValue());
        Assertions.assertEquals("nach-utr", nach.path("utr").textValue());
        Assertions.assertFalse(nach.has("futureField"));
    }
}
