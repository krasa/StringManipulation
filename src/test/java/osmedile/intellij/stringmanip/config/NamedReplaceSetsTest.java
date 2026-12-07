package osmedile.intellij.stringmanip.config;

import com.intellij.util.xmlb.XmlSerializer;
import org.jdom.Element;
import org.junit.Assert;
import org.junit.Test;
import osmedile.intellij.stringmanip.replace.gui.ReplaceCompositeModel;
import osmedile.intellij.stringmanip.replace.gui.ReplaceItemModel;

import java.util.List;

public class NamedReplaceSetsTest {

	private static ReplaceCompositeModel set(String from, String to) {
		ReplaceItemModel item = new ReplaceItemModel();
		item.setFrom(from);
		item.setTo(to);
		item.setRegex(true);
		item.setEnabled(true);
		ReplaceCompositeModel model = new ReplaceCompositeModel();
		model.add(item);
		model.add(new ReplaceItemModel()); // empty row, as the form always appends one
		return model;
	}

	@Test
	public void saveStoresTrimmedNameAndCopyWithoutEmptyItems() {
		PluginPersistentStateComponent state = new PluginPersistentStateComponent();
		ReplaceCompositeModel model = set("a+", "b");

		state.saveNamedReplaceSet("  clean up SQL ", model);

		ReplaceCompositeModel saved = state.findNamedReplaceSet("clean up SQL");
		Assert.assertNotNull(saved);
		Assert.assertEquals("clean up SQL", saved.getName());
		Assert.assertEquals(1, saved.getItems().size());
		Assert.assertEquals("a+", saved.getItems().get(0).getFrom());
		Assert.assertNotSame(model, saved);
		Assert.assertNull("original is left unchanged", model.getName());
		Assert.assertEquals(2, model.getItems().size());
	}

	@Test
	public void saveUnderExistingNameReplacesSet() {
		PluginPersistentStateComponent state = new PluginPersistentStateComponent();
		state.saveNamedReplaceSet("x", set("1", "2"));
		state.saveNamedReplaceSet("y", set("3", "4"));

		state.saveNamedReplaceSet("x", set("5", "6"));

		Assert.assertEquals(2, state.getNamedReplaceSets().size());
		Assert.assertEquals("5", state.findNamedReplaceSet("x").getItems().get(0).getFrom());
	}

	@Test
	public void namesDifferingOnlyInCaseAreDistinct() {
		PluginPersistentStateComponent state = new PluginPersistentStateComponent();
		state.saveNamedReplaceSet("Set", set("1", "2"));
		state.saveNamedReplaceSet("set", set("3", "4"));

		Assert.assertEquals(2, state.getNamedReplaceSets().size());
	}

	@Test
	public void namedSetsAreNotLimitedLikeHistory() {
		PluginPersistentStateComponent state = new PluginPersistentStateComponent();
		int count = PluginPersistentStateComponent.MAX_HISTORY + 5;
		for (int i = 0; i < count; i++) {
			state.saveNamedReplaceSet("set " + i, set(String.valueOf(i), "x"));
			state.addToHistory(set(String.valueOf(i), "x"));
		}

		Assert.assertEquals(count, state.getNamedReplaceSets().size());
		Assert.assertEquals(PluginPersistentStateComponent.MAX_HISTORY, state.getReplaceHistory().size());
	}

	@Test
	public void rename() {
		PluginPersistentStateComponent state = new PluginPersistentStateComponent();
		state.saveNamedReplaceSet("old", set("1", "2"));
		state.saveNamedReplaceSet("taken", set("3", "4"));

		Assert.assertFalse("name already taken", state.renameNamedReplaceSet("old", "taken"));
		Assert.assertFalse("set does not exist", state.renameNamedReplaceSet("missing", "new"));
		Assert.assertTrue("same name is allowed", state.renameNamedReplaceSet("old", " old "));
		Assert.assertTrue(state.renameNamedReplaceSet("old", " new "));

		Assert.assertNull(state.findNamedReplaceSet("old"));
		Assert.assertEquals("1", state.findNamedReplaceSet("new").getItems().get(0).getFrom());
	}

	@Test
	public void remove() {
		PluginPersistentStateComponent state = new PluginPersistentStateComponent();
		state.saveNamedReplaceSet("gone", set("1", "2"));
		state.saveNamedReplaceSet("kept", set("3", "4"));

		Assert.assertTrue(state.removeNamedReplaceSet("gone"));
		Assert.assertFalse(state.removeNamedReplaceSet("gone"));
		Assert.assertEquals(List.of("kept"), state.getNamedReplaceSets().stream().map(ReplaceCompositeModel::getName).toList());
	}

	@Test(expected = IllegalArgumentException.class)
	public void blankNameIsRejected() {
		new PluginPersistentStateComponent().saveNamedReplaceSet("   ", set("1", "2"));
	}

	@Test
	public void namedSetsSurviveSerialization() {
		PluginPersistentStateComponent state = new PluginPersistentStateComponent();
		state.saveNamedReplaceSet("special <&\"'>", set("(\\d+)-(\\d+)", "$2-$1"));

		Element xml = XmlSerializer.serialize(state);
		PluginPersistentStateComponent loaded = XmlSerializer.deserialize(xml, PluginPersistentStateComponent.class);

		ReplaceCompositeModel set = loaded.findNamedReplaceSet("special <&\"'>");
		Assert.assertNotNull(set);
		ReplaceItemModel item = set.getItems().get(0);
		Assert.assertEquals("(\\d+)-(\\d+)", item.getFrom());
		Assert.assertEquals("$2-$1", item.getTo());
		Assert.assertTrue(item.isRegex());
		Assert.assertTrue(item.isEnabled());
	}
}
