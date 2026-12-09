/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.definition.internal.parser;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.xml.Document;
import com.liferay.portal.kernel.xml.SAXReaderUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.workflow.kaleo.definition.HTTPRequestNode;
import com.liferay.portal.workflow.kaleo.definition.Setting;
import com.liferay.portal.xml.SAXReaderImpl;

import java.util.HashMap;
import java.util.Map;

import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Feliphe Marinho
 */
public class HTTPRequestNodeParserTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@BeforeClass
	public static void setUpClass() {
		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(new JSONFactoryImpl());

		SAXReaderUtil saxReaderUtil = new SAXReaderUtil();

		saxReaderUtil.setSAXReader(new SAXReaderImpl());
	}

	@Test
	public void testParse() throws Exception {
		String description = RandomTestUtil.randomString();
		String httpMethod = RandomTestUtil.randomString();
		String metadata = RandomTestUtil.randomString();
		String name = RandomTestUtil.randomString();
		String requestBody = RandomTestUtil.randomString();
		String timeout = String.valueOf(RandomTestUtil.randomInt());
		String url = RandomTestUtil.randomString();

		Document document = SAXReaderUtil.read(
			StringBundler.concat(
				"<http-request><description>", description,
				"</description><http-method>", httpMethod,
				"</http-method><input-variables>[{\"name\": \"input\"}]",
				"</input-variables><metadata>", metadata, "</metadata><name>",
				name, "</name><output-variables>[{\"name\": \"output\"}]",
				"</output-variables><request-body> ", requestBody,
				" </request-body><timeout>", timeout, "</timeout><url>", url,
				"</url></http-request>"));

		HTTPRequestNode httpRequestNode = _httpRequestNodeParser.parse(
			document.getRootElement());

		Assert.assertEquals(description, httpRequestNode.getDescription());
		Assert.assertEquals(metadata, httpRequestNode.getMetadata());
		Assert.assertEquals(name, httpRequestNode.getName());

		Map<String, String> settings = new HashMap<>();

		for (Setting setting : httpRequestNode.getSettings()) {
			settings.put(setting.getName(), setting.getValue());
		}

		Assert.assertEquals(
			HashMapBuilder.put(
				"httpMethod", httpMethod
			).put(
				"inputVariables", "[{\"name\":\"input\"}]"
			).put(
				"outputVariables", "[{\"name\":\"output\"}]"
			).put(
				"requestBody", requestBody
			).put(
				"timeout", timeout
			).put(
				"url", url
			).build(),
			settings);
	}

	private final HTTPRequestNodeParser _httpRequestNodeParser =
		new HTTPRequestNodeParser();

}