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

import com.phonepe.sdk.pg.common.models.response.CallbackResponse;
import com.phonepe.sdk.pg.common.models.response.OrderStatusResponse;
import com.phonepe.sdk.pg.common.models.response.PaymentDetail;
import com.phonepe.sdk.pg.common.models.response.PaymentRefundDetail;
import com.phonepe.sdk.pg.common.models.response.RefundStatusResponse;
import com.phonepe.sdk.pg.payments.v2.customcheckout.CustomCheckoutConstants;
import com.phonepe.sdk.pg.payments.v2.standardcheckout.StandardCheckoutConstants;
import com.phonepe.sdk.pg.subscription.v2.SubscriptionConstants;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class InstrumentTypeMappingTest extends PaymentInstrumentBaseSetup {

    private static final List<String> PAYMENT_MODES = List.of(
            "UPI_COLLECT", "UPI_INTENT", "PPE_INTENT", "PPE_QR", "PPE_COLLECT",
            "UPI_QR", "CARD", "TOKEN", "ALT_ID", "NET_BANKING", "CORPORATE_NET_BANKING",
            "NET_BANKING_INTENT", "NET_BANKING_QR", "UPI_AUTO_PAY", "PCI_CARD",
            "PCI_TOKEN", "PCI_ALT_ID", "PCI_MERCHANT_USER_CARD", "ENACH_ACCOUNT");

    @Test
    void mapsHermesInstrumentTypesInOrderStatusAcrossClients() {
        for (String endpoint : List.of(
                StandardCheckoutConstants.ORDER_STATUS_API,
                CustomCheckoutConstants.ORDER_STATUS_API,
                SubscriptionConstants.ORDER_STATUS_API)) {
            addStubForGetRequest(String.format(endpoint, merchantOrderId), 200, paymentDetailsJson());
        }

        for (OrderStatusResponse response : List.of(
                standardCheckoutClient.getOrderStatus(merchantOrderId),
                customCheckoutClient.getOrderStatus(merchantOrderId),
                subscriptionClient.getOrderStatus(merchantOrderId))) {
            Assertions.assertEquals(PAYMENT_MODES, response.getPaymentDetails().stream()
                    .map(PaymentDetail::getPaymentMode)
                    .map(Enum::name)
                    .toList());
        }
    }

    @Test
    void mapsHermesInstrumentTypesInRefundStatusAcrossClients() {
        String refundId = "refund";
        String path = String.format(StandardCheckoutConstants.REFUND_STATUS_API, refundId);
        addStubForGetRequest(path, 200, paymentDetailsJson());

        for (RefundStatusResponse response : List.of(
                standardCheckoutClient.getRefundStatus(refundId),
                customCheckoutClient.getRefundStatus(refundId),
                subscriptionClient.getRefundStatus(refundId))) {
            Assertions.assertEquals(PAYMENT_MODES, response.getPaymentDetails().stream()
                    .map(PaymentRefundDetail::getPaymentMode)
                    .map(Enum::name)
                    .toList());
        }
    }

    @Test
    void mapsHermesInstrumentTypesInValidatedCallbacksAcrossClients() {
        String body = "{\"event\":\"checkout.order.completed\",\"payload\":" + paymentDetailsJson() + "}";
        String authorization = "bc842c31a9e54efe320d30d948be61291f3ceee4766e36ab25fa65243cd76e0e";

        for (CallbackResponse response : List.of(
                standardCheckoutClient.validateCallback("username", "password", authorization, body),
                customCheckoutClient.validateCallback("username", "password", authorization, body),
                subscriptionClient.validateCallback("username", "password", authorization, body))) {
            Assertions.assertEquals(PAYMENT_MODES, response.getPayload().getPaymentDetails().stream()
                    .map(PaymentDetail::getPaymentMode)
                    .map(Enum::name)
                    .toList());
        }
    }

    private String paymentDetailsJson() {
        return "{\"paymentDetails\":[" + PAYMENT_MODES.stream()
                .map(mode -> "{\"paymentMode\":\"" + mode + "\",\"state\":\"COMPLETED\",\"amount\":100}")
                .collect(Collectors.joining(",")) + "]}";
    }
}
