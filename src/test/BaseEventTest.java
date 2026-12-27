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
import com.phonepe.sdk.pg.common.events.models.BaseEvent;
import com.phonepe.sdk.pg.common.events.models.enums.EventState;
import com.phonepe.sdk.pg.common.events.models.enums.EventType;
import com.phonepe.sdk.pg.common.events.models.enums.FlowType;
import com.phonepe.sdk.pg.common.exception.PhonePeException;
import com.phonepe.sdk.pg.common.models.request.PgPaymentRequest;
import com.phonepe.sdk.pg.common.models.request.instruments.PaymentV2Instrument;
import com.phonepe.sdk.pg.payments.v2.models.request.PgPaymentFlow;
import com.phonepe.sdk.pg.subscription.v2.SubscriptionConstants;
import com.phonepe.sdk.pg.subscription.v2.models.request.SubscriptionSetupPaymentFlow;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class BaseEventTest {

	@Test
	void buildSubscriptionSetupEventHandlesNonSetupPaymentFlow() {
		PgPaymentRequest request = PgPaymentRequest.UpiQrRequestBuilder()
				.merchantOrderId("ORDER_SUB_SETUP_1")
				.amount(1000L)
				.build();

		BaseEvent event = BaseEvent.buildSubscriptionSetupEvent(
				EventState.SUCCESS,
				request,
				SubscriptionConstants.SETUP_API,
				EventType.SETUP_SUCCESS);

		Assertions.assertEquals("ORDER_SUB_SETUP_1", event.getMerchantOrderId());
		Assertions.assertEquals(FlowType.SUBSCRIPTION, event.getData().getFlowType());
		Assertions.assertNull(event.getData().getPaymentInstrument());
		Assertions.assertNull(event.getData().getTargetApp());
		Assertions.assertNull(event.getData().getSubscriptionEventData().getMerchantSubscriptionId());
		Assertions.assertNull(event.getData().getSubscriptionEventData().getSubscriptionExpireAt());
	}

	@Test
	void buildSubscriptionSetupEventHandlesNullPaymentFlowAndPreservesFailure() {
		PgPaymentRequest request = PgPaymentRequest.UpiQrRequestBuilder()
				.merchantOrderId("ORDER_SUB_SETUP_2")
				.amount(1000L)
				.build();
		request.setPaymentFlow(null);
		PhonePeException failure = new PhonePeException(400, "Invalid flow");

		BaseEvent event = BaseEvent.buildSubscriptionSetupEvent(
				EventState.FAILED,
				request,
				SubscriptionConstants.SETUP_API,
				EventType.SETUP_FAILED,
				failure);

		Assertions.assertEquals("ORDER_SUB_SETUP_2", event.getMerchantOrderId());
		Assertions.assertEquals("PhonePeException", event.getData().getExceptionClass());
		Assertions.assertEquals("Invalid flow", event.getData().getExceptionMessage());
		Assertions.assertEquals(400, event.getData().getExceptionHttpStatusCode());
	}

	@Test
	void buildSubscriptionSetupEventHandlesNullInstrumentType() {
		PaymentV2Instrument instrumentWithNullType = new PaymentV2Instrument(null) {};
		PgPaymentRequest request = PgPaymentRequest.UpiQrRequestBuilder()
				.merchantOrderId("ORDER_SUB_SETUP_3")
				.amount(1000L)
				.build();
		request.setPaymentFlow(
				SubscriptionSetupPaymentFlow.builder()
						.merchantSubscriptionId("SUB_1")
						.paymentMode(instrumentWithNullType)
						.build());

		BaseEvent event = BaseEvent.buildSubscriptionSetupEvent(
				EventState.SUCCESS,
				request,
				SubscriptionConstants.SETUP_API,
				EventType.SETUP_SUCCESS);

		Assertions.assertNull(event.getData().getPaymentInstrument());
		Assertions.assertNull(event.getData().getTargetApp());
		Assertions.assertEquals(
				"SUB_1", event.getData().getSubscriptionEventData().getMerchantSubscriptionId());
	}

	@Test
	void buildSubscriptionNotifyEventHandlesNonRedemptionPaymentFlow() {
		PgPaymentRequest request = PgPaymentRequest.UpiQrRequestBuilder()
				.merchantOrderId("ORDER_SUB_NOTIFY_1")
				.amount(1000L)
				.build();

		BaseEvent event = BaseEvent.buildSubscriptionNotifyEvent(
				EventState.SUCCESS,
				request,
				SubscriptionConstants.NOTIFY_API,
				EventType.NOTIFY_SUCCESS);

		Assertions.assertEquals("ORDER_SUB_NOTIFY_1", event.getMerchantOrderId());
		Assertions.assertEquals(FlowType.SUBSCRIPTION, event.getData().getFlowType());
		Assertions.assertNull(event.getData().getSubscriptionEventData().getMerchantSubscriptionId());
	}

	@Test
	void buildSubscriptionNotifyEventHandlesNullPaymentFlowAndPreservesFailure() {
		PgPaymentRequest request = PgPaymentRequest.UpiQrRequestBuilder()
				.merchantOrderId("ORDER_SUB_NOTIFY_2")
				.amount(1000L)
				.build();
		request.setPaymentFlow(null);
		PhonePeException failure = new PhonePeException(400, "Invalid notify flow");

		BaseEvent event = BaseEvent.buildSubscriptionNotifyEvent(
				EventState.FAILED,
				request,
				SubscriptionConstants.NOTIFY_API,
				EventType.NOTIFY_FAILED,
				failure);

		Assertions.assertEquals("ORDER_SUB_NOTIFY_2", event.getMerchantOrderId());
		Assertions.assertNull(event.getData().getSubscriptionEventData().getMerchantSubscriptionId());
		Assertions.assertEquals("PhonePeException", event.getData().getExceptionClass());
		Assertions.assertEquals("Invalid notify flow", event.getData().getExceptionMessage());
		Assertions.assertEquals(400, event.getData().getExceptionHttpStatusCode());
	}

	@Test
	void buildCustomCheckoutPayEventHandlesNullInstrumentType() {
		PaymentV2Instrument instrumentWithNullType = new PaymentV2Instrument(null) {};
		PgPaymentRequest request = PgPaymentRequest.UpiQrRequestBuilder()
				.merchantOrderId("ORDER_CUSTOM_1")
				.amount(1000L)
				.build();
		request.setPaymentFlow(
				PgPaymentFlow.builder()
						.paymentMode(instrumentWithNullType)
						.build());

		BaseEvent event = BaseEvent.buildCustomCheckoutPayEvent(
				EventState.SUCCESS,
				request,
				"/payments/v2/pay",
				EventType.PAY_SUCCESS);

		Assertions.assertEquals("ORDER_CUSTOM_1", event.getMerchantOrderId());
		Assertions.assertNull(event.getData().getPaymentInstrument());
		Assertions.assertNull(event.getData().getTargetApp());
	}
}
