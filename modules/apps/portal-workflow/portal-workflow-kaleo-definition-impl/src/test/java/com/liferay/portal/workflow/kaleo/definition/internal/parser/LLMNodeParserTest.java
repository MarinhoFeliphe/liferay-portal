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
import com.liferay.portal.workflow.kaleo.definition.LLM;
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
public class LLMNodeParserTest {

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
		String metadata = RandomTestUtil.randomString();
		String modelLocation = RandomTestUtil.randomString();
		String modelName = RandomTestUtil.randomString();
		String modelProvider = RandomTestUtil.randomString();
		String name = RandomTestUtil.randomString();
		String prompt = RandomTestUtil.randomString();
		String rag = RandomTestUtil.randomString();
		String userMessage = RandomTestUtil.randomString();

		Document document = SAXReaderUtil.read(
			StringBundler.concat(
				"<llm><description>", description,
				"</description><input-variables>[{\"name\": \"input\"}]",
				"</input-variables><metadata>", metadata,
				"</metadata><model-location>", modelLocation,
				"</model-location><model-name>", modelName,
				"</model-name><model-provider>", modelProvider,
				"</model-provider><name>", name,
				"</name><output-variables>[{\"name\": \"output\"}]",
				"</output-variables><parameters>[{\"name\": \"parameter\"}]",
				"</parameters><prompt>", prompt, "</prompt><rag>", rag,
				"</rag><tools>[{\"name\": \"tool\"}]</tools><user-message>",
				userMessage, "</user-message></llm>"));

		LLM llm = _llmNodeParser.parse(document.getRootElement());

		Assert.assertEquals(description, llm.getDescription());
		Assert.assertEquals(metadata, llm.getMetadata());
		Assert.assertEquals(name, llm.getName());

		Map<String, String> settings = new HashMap<>();

		for (Setting setting : llm.getSettings()) {
			settings.put(setting.getName(), setting.getValue());
		}

		Assert.assertEquals(
			HashMapBuilder.put(
				"inputVariables", "[{\"name\":\"input\"}]"
			).put(
				"modelLocation", modelLocation
			).put(
				"modelName", modelName
			).put(
				"modelProvider", modelProvider
			).put(
				"outputVariables", "[{\"name\":\"output\"}]"
			).put(
				"parameters", "[{\"name\":\"parameter\"}]"
			).put(
				"prompt", prompt
			).put(
				"rag", rag
			).put(
				"tools", "[{\"name\":\"tool\"}]"
			).put(
				"userMessage", userMessage
			).build(),
			settings);
	}

	private final LLMNodeParser _llmNodeParser = new LLMNodeParser();

}