/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.definition.internal.parser;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.xml.Document;
import com.liferay.portal.kernel.xml.SAXReaderUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.workflow.kaleo.definition.Action;
import com.liferay.portal.workflow.kaleo.definition.Condition;
import com.liferay.portal.workflow.kaleo.definition.ScriptLanguage;
import com.liferay.portal.workflow.kaleo.definition.Timer;
import com.liferay.portal.xml.SAXReaderImpl;

import java.util.Set;

import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Feliphe Marinho
 */
public class ConditionNodeParserTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@BeforeClass
	public static void setUpClass() {
		SAXReaderUtil saxReaderUtil = new SAXReaderUtil();

		saxReaderUtil.setSAXReader(new SAXReaderImpl());
	}

	@Test
	public void testParse() throws Exception {
		String actionName = RandomTestUtil.randomString();
		String description = RandomTestUtil.randomString();
		String metadata = RandomTestUtil.randomString();
		String name = RandomTestUtil.randomString();
		String script = RandomTestUtil.randomString();
		String scriptRequiredContexts = RandomTestUtil.randomString();
		String timerName = RandomTestUtil.randomString();

		Document document = SAXReaderUtil.read(
			StringBundler.concat(
				"<condition><actions><action><name>", actionName,
				"</name><script>", RandomTestUtil.randomString(),
				"</script><script-language>groovy</script-language>",
				"</action></actions><description>", description,
				"</description><metadata>", metadata, "</metadata><name>", name,
				"</name><script>", script,
				"</script><script-language>groovy</script-language>",
				"<script-required-contexts>", scriptRequiredContexts,
				"</script-required-contexts><timers><timer><name>", timerName,
				"</name><delay><duration>", RandomTestUtil.randomInt(),
				"</duration><scale>minute</scale></delay></timer></timers>",
				"</condition>"));

		Condition condition = _conditionNodeParser.parse(
			document.getRootElement());

		Set<Action> actions = condition.getActions();

		Assert.assertEquals(actions.toString(), 1, actions.size());

		for (Action action : actions) {
			Assert.assertEquals(actionName, action.getName());
		}

		Assert.assertEquals(description, condition.getDescription());
		Assert.assertEquals(metadata, condition.getMetadata());
		Assert.assertEquals(name, condition.getName());
		Assert.assertEquals(script, condition.getScript());
		Assert.assertEquals(
			ScriptLanguage.GROOVY, condition.getScriptLanguage());
		Assert.assertEquals(
			scriptRequiredContexts, condition.getScriptRequiredContexts());

		Set<Timer> timers = condition.getTimers();

		Assert.assertEquals(timers.toString(), 1, timers.size());

		for (Timer timer : timers) {
			Assert.assertEquals(timerName, timer.getName());
		}
	}

	private final ConditionNodeParser _conditionNodeParser =
		new ConditionNodeParser();

}