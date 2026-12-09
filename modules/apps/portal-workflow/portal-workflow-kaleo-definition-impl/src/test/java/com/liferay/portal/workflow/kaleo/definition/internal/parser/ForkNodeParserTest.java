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
import com.liferay.portal.workflow.kaleo.definition.Fork;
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
public class ForkNodeParserTest {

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
		String timerName = RandomTestUtil.randomString();

		Document document = SAXReaderUtil.read(
			StringBundler.concat(
				"<fork><actions><action><name>", actionName, "</name><script>",
				RandomTestUtil.randomString(),
				"</script><script-language>groovy</script-language>",
				"</action></actions><description>", description,
				"</description><metadata>", metadata, "</metadata><name>", name,
				"</name><timers><timer><name>", timerName,
				"</name><delay><duration>", RandomTestUtil.randomInt(),
				"</duration><scale>minute</scale></delay></timer></timers>",
				"</fork>"));

		Fork fork = _forkNodeParser.parse(document.getRootElement());

		Set<Action> actions = fork.getActions();

		Assert.assertEquals(actions.toString(), 1, actions.size());

		for (Action action : actions) {
			Assert.assertEquals(actionName, action.getName());
		}

		Assert.assertEquals(description, fork.getDescription());
		Assert.assertEquals(metadata, fork.getMetadata());
		Assert.assertEquals(name, fork.getName());

		Set<Timer> timers = fork.getTimers();

		Assert.assertEquals(timers.toString(), 1, timers.size());

		for (Timer timer : timers) {
			Assert.assertEquals(timerName, timer.getName());
		}
	}

	private final ForkNodeParser _forkNodeParser = new ForkNodeParser();

}