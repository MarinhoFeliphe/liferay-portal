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
import com.liferay.portal.workflow.kaleo.definition.AIHubAgent;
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
public class AIHubAgentNodeParserTest {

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
		String agentDefinitionExternalReferenceCode =
			RandomTestUtil.randomString();
		String description = RandomTestUtil.randomString();
		String metadata = RandomTestUtil.randomString();
		String name = RandomTestUtil.randomString();
		String timeout = String.valueOf(RandomTestUtil.randomInt());

		Document document = SAXReaderUtil.read(
			StringBundler.concat(
				"<ai-hub-agent><agent-definition-external-reference-code>",
				agentDefinitionExternalReferenceCode,
				"</agent-definition-external-reference-code><description>",
				description,
				"</description><input-variables>[{\"name\": \"input\"}]",
				"</input-variables><metadata>", metadata, "</metadata><name>",
				name, "</name><output-variables>[{\"name\": \"output\"}]",
				"</output-variables><timeout>", timeout,
				"</timeout></ai-hub-agent>"));

		AIHubAgent aiHubAgent = _aiHubAgentNodeParser.parse(
			document.getRootElement());

		Assert.assertEquals(description, aiHubAgent.getDescription());
		Assert.assertEquals(metadata, aiHubAgent.getMetadata());
		Assert.assertEquals(name, aiHubAgent.getName());

		Map<String, String> settings = new HashMap<>();

		for (Setting setting : aiHubAgent.getSettings()) {
			settings.put(setting.getName(), setting.getValue());
		}

		Assert.assertEquals(
			HashMapBuilder.put(
				"agentDefinitionExternalReferenceCode",
				agentDefinitionExternalReferenceCode
			).put(
				"inputVariables", "[{\"name\":\"input\"}]"
			).put(
				"outputVariables", "[{\"name\":\"output\"}]"
			).put(
				"timeout", timeout
			).build(),
			settings);
	}

	private final AIHubAgentNodeParser _aiHubAgentNodeParser =
		new AIHubAgentNodeParser();

}