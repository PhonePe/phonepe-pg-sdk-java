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
import com.phonepe.sdk.pg.common.models.response.paymentinstruments.CorporateNetBankingPaymentInstrumentV2;
import com.phonepe.sdk.pg.common.models.response.paymentinstruments.CreditLinePaymentInstrumentV2;
import com.phonepe.sdk.pg.common.models.response.paymentinstruments.PaymentInstrumentV2;
import com.phonepe.sdk.pg.common.models.response.paymentinstruments.PaymentInstrumentV2.PaymentInstrumentType;
import com.phonepe.sdk.pg.common.models.response.rails.EnachPaymentRail;
import com.phonepe.sdk.pg.common.models.response.rails.PaymentRail;
import com.phonepe.sdk.pg.common.models.response.rails.PaymentRail.PaymentRailType;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class NewInstrumentAndRailModelsTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void corporateNetBankingInstrumentBuilderAndAccessors() {
        CorporateNetBankingPaymentInstrumentV2 instrument =
                CorporateNetBankingPaymentInstrumentV2.builder()
                        .bankId("bank")
                        .bankName("name")
                        .brn("brn")
                        .arn("arn")
                        .build();

        Assertions.assertEquals(PaymentInstrumentType.CORPORATE_NET_BANKING, instrument.getType());
        Assertions.assertEquals("bank", instrument.getBankId());
        Assertions.assertEquals("name", instrument.getBankName());
        Assertions.assertEquals("brn", instrument.getBrn());
        Assertions.assertEquals("arn", instrument.getArn());

        CorporateNetBankingPaymentInstrumentV2 other = new CorporateNetBankingPaymentInstrumentV2();
        Assertions.assertEquals(PaymentInstrumentType.CORPORATE_NET_BANKING, other.getType());
        Assertions.assertNotEquals(instrument, other);
        other.setBankId("bank");
        other.setBankName("name");
        other.setBrn("brn");
        other.setArn("arn");
        Assertions.assertEquals(instrument, other);
        Assertions.assertEquals(instrument.hashCode(), other.hashCode());
        Assertions.assertTrue(instrument.toString().contains("brn"));
        Object nullObject = null;
        Object otherType = "string";
        Assertions.assertNotEquals(instrument, nullObject);
        Assertions.assertNotEquals(instrument, otherType);

        other.setArn("different");
        Assertions.assertNotEquals(instrument, other);
        other.setArn("arn");
        other.setBrn("different");
        Assertions.assertNotEquals(instrument, other);
        other.setBrn("brn");
        other.setBankName("different");
        Assertions.assertNotEquals(instrument, other);
        other.setBankName("name");
        other.setBankId("different");
        Assertions.assertNotEquals(instrument, other);
    }

    @Test
    void corporateNetBankingAndCreditLineInstrumentsDeserializeByType() throws Exception {
        PaymentInstrumentV2 corporate =
                mapper.readValue(
                        "{\"type\":\"CORPORATE_NET_BANKING\",\"bankId\":\"b\",\"brn\":\"r\","
                                + "\"unknown\":\"ignored\"}",
                        PaymentInstrumentV2.class);
        Assertions.assertTrue(corporate instanceof CorporateNetBankingPaymentInstrumentV2);
        Assertions.assertEquals("r", ((CorporateNetBankingPaymentInstrumentV2) corporate).getBrn());

        PaymentInstrumentV2 creditLine =
                mapper.readValue(
                        "{\"type\":\"CREDIT_LINE\",\"providerAccountType\":\"p\"}",
                        PaymentInstrumentV2.class);
        Assertions.assertTrue(creditLine instanceof CreditLinePaymentInstrumentV2);
        Assertions.assertEquals(
                "p", ((CreditLinePaymentInstrumentV2) creditLine).getProviderAccountType());
    }

    @Test
    void enachPaymentRailBuilderAndAccessors() throws Exception {
        EnachPaymentRail rail = EnachPaymentRail.builder().utr("utr").build();
        Assertions.assertEquals(PaymentRailType.NACH, rail.getType());
        Assertions.assertEquals("utr", rail.getUtr());

        EnachPaymentRail other = new EnachPaymentRail();
        Assertions.assertEquals(PaymentRailType.NACH, other.getType());
        Assertions.assertNotEquals(rail, other);
        other.setUtr("utr");
        Assertions.assertEquals(rail, other);
        Assertions.assertEquals(rail.hashCode(), other.hashCode());
        Assertions.assertTrue(rail.toString().contains("utr"));
        Object nullObject = null;
        Object otherType = "string";
        Assertions.assertNotEquals(rail, nullObject);
        Assertions.assertNotEquals(rail, otherType);

        PaymentRail parsed =
                mapper.readValue("{\"type\":\"NACH\",\"utr\":\"u1\",\"x\":1}", PaymentRail.class);
        Assertions.assertTrue(parsed instanceof EnachPaymentRail);
        Assertions.assertEquals("u1", ((EnachPaymentRail) parsed).getUtr());
    }
}
