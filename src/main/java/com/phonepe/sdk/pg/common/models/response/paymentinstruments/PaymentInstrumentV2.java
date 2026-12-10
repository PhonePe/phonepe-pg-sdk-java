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
package com.phonepe.sdk.pg.common.models.response.paymentinstruments;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import lombok.Data;
import lombok.NoArgsConstructor;

@JsonTypeInfo(
		use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.EXISTING_PROPERTY, property = "type")
@JsonSubTypes({
		@JsonSubTypes.Type(name = "WALLET", value = WalletPaymentInstrumentV2.class),
		@JsonSubTypes.Type(name = "EGV", value = EGVPaymentInstrumentV2.class),
		@JsonSubTypes.Type(name = "NET_BANKING", value = NetBankingPaymentInstrumentV2.class),
		@JsonSubTypes.Type(name = "ACCOUNT", value = AccountPaymentInstrumentV2.class),
		@JsonSubTypes.Type(name = "CREDIT_CARD", value = CreditCardPaymentInstrumentV2.class),
		@JsonSubTypes.Type(name = "DEBIT_CARD", value = DebitCardPaymentInstrumentV2.class),
		@JsonSubTypes.Type(name = "CORPORATE_NET_BANKING", value = CorporateNetBankingPaymentInstrumentV2.class),
		@JsonSubTypes.Type(name = "CREDIT_LINE", value = CreditLinePaymentInstrumentV2.class)
})
@NoArgsConstructor
@Data
public abstract class PaymentInstrumentV2 {

	private PaymentInstrumentType type;

	public PaymentInstrumentV2(PaymentInstrumentType type) {
		this.type = type;
	}

	public enum PaymentInstrumentType {
		WALLET, EGV, ACCOUNT, CREDIT_CARD, DEBIT_CARD, NET_BANKING, CORPORATE_NET_BANKING, CREDIT_LINE
	}
}
