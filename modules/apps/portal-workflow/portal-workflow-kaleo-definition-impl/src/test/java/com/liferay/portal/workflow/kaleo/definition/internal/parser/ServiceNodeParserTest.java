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
import com.liferay.portal.workflow.kaleo.definition.ServiceNode;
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
public class ServiceNodeParserTest {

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
		String javaDelegate = RandomTestUtil.randomString();
		String metadata = RandomTestUtil.randomString();
		String name = RandomTestUtil.randomString();

		Document document = SAXReaderUtil.read(
			StringBundler.concat(
				"<service><description>", description,
				"</description><input-variables>[{\"name\": \"input\"}]",
				"</input-variables><java-delegate>", javaDelegate,
				"</java-delegate><metadata>", metadata, "</metadata><name>",
				name, "</name><output-variables>[{\"name\": \"output\"}]",
				"</output-variables></service>"));

		ServiceNode serviceNode = _serviceNodeParser.parse(
			document.getRootElement());

		Assert.assertEquals(description, serviceNode.getDescription());
		Assert.assertEquals(metadata, serviceNode.getMetadata());
		Assert.assertEquals(name, serviceNode.getName());

		Map<String, String> settings = new HashMap<>();

		for (Setting setting : serviceNode.getSettings()) {
			settings.put(setting.getName(), setting.getValue());
		}

		Assert.assertEquals(
			HashMapBuilder.put(
				"inputVariables", "[{\"name\":\"input\"}]"
			).put(
				"javaDelegate", javaDelegate
			).put(
				"outputVariables", "[{\"name\":\"output\"}]"
			).build(),
			settings);
	}

	private final ServiceNodeParser _serviceNodeParser =
		new ServiceNodeParser();

}