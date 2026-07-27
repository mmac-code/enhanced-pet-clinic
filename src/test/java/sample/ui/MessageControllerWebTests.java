/*
 * Copyright 2012-2014 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *	  http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package sample.ui;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

/**
 * A Basic Spring MVC Test for the Sample Controller"
 *
 * @author Biju Kunjummen
 * @author Doo-Hwan, Kwak
 */
@SpringBootTest(classes = SampleWebUiApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class MessageControllerWebTests extends BaseTests {

	@Test
	public void testCreate() throws Exception {
		ResponseEntity<String> page = executeLogin("user", "user");
		page = getPage("http://localhost:" + this.port + "/messages?form");

		String body = page.getBody();
		assertNotNull(body, "Body was null");

		MultiValueMap<String, String> form = new LinkedMultiValueMap<String, String>();
		form.set("summary", "summary");
		form.set("messageText", "messageText");
		form.set("_csrf", csrfValue);

		String formAction = getFormAction(page);

		page = postPage(formAction, form);
		body = page.getBody();

		assertTrue(body == null || body.contains("alert alert-danger"), "Error creating message.");
		assertTrue(page.getStatusCode() == HttpStatus.FOUND,
				"Status was not FOUND (redirect), means message was not created properly.");

		page = getPage(page.getHeaders().getLocation());

		body = page.getBody();
		assertTrue(body.contains("Successfully created a new message"), "Error creating message.");
	}
}
