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
import com.phonepe.sdk.pg.common.CommonUtils;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

public class CallbackValidationTest {

    private static final String USERNAME = "merchantUser";
    private static final String PASSWORD = "merchantPassword";

    @Test
    void test_authorization_matching_the_credentials_is_accepted() {
        String authorization = CommonUtils.calculateSha256(USERNAME, PASSWORD);
        Assertions.assertTrue(CommonUtils.isCallbackValid(USERNAME, PASSWORD, authorization));
    }

    @Test
    void test_authorization_that_differs_in_one_character_is_rejected() {
        String authorization = CommonUtils.calculateSha256(USERNAME, PASSWORD);
        String first = authorization.substring(0, 1);
        String tampered = (first.equals("a") ? "b" : "a") + authorization.substring(1);
        Assertions.assertFalse(CommonUtils.isCallbackValid(USERNAME, PASSWORD, tampered));
    }

    @Test
    void test_authorization_for_other_credentials_is_rejected() {
        String authorization = CommonUtils.calculateSha256(USERNAME, "anotherPassword");
        Assertions.assertFalse(CommonUtils.isCallbackValid(USERNAME, PASSWORD, authorization));
    }

    @Test
    void test_missing_or_empty_authorization_is_rejected() {
        Assertions.assertFalse(CommonUtils.isCallbackValid(USERNAME, PASSWORD, null));
        Assertions.assertFalse(CommonUtils.isCallbackValid(USERNAME, PASSWORD, ""));
    }
}
