package osmedile.intellij.stringmanip.replace.gui;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.InputValidator;
import com.intellij.openapi.ui.Messages;
import com.intellij.ui.CollectionListModel;
import com.intellij.ui.DoubleClickListener;
import com.intellij.ui.JBSplitter;
import com.intellij.ui.ScrollPaneFactory;
import com.intellij.ui.SimpleListCellRenderer;
import com.intellij.ui.ToolbarDecorator;
import com.intellij.ui.components.JBList;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import osmedile.intellij.stringmanip.config.PluginPersistentStateComponent;

import javax.swing.*;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import static osmedile.intellij.stringmanip.StringManipulationBundle.message;

/**
 * List of the named replace sets with a preview. Renaming and removing take effect immediately.
 */
public class NamedSetsForm {
	private static final Comparator<ReplaceCompositeModel> BY_NAME =
			Comparator.comparing(ReplaceCompositeModel::getName, String.CASE_INSENSITIVE_ORDER)
					.thenComparing(ReplaceCompositeModel::getName);

	public final JComponent root;
	private final Project project;
	private final CollectionListModel<ReplaceCompositeModel> listModel = new CollectionListModel<>();
	private final JBList<ReplaceCompositeModel> list = new JBList<>(listModel);
	private final CompositeForm preview = new CompositeForm(null, true);

	public NamedSetsForm(Project project, @Nullable String initiallySelectedName) {
		this.project = project;
		list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		list.setCellRenderer(SimpleListCellRenderer.create("", ReplaceCompositeModel::getName));
		list.addListSelectionListener(e -> {
			if (!e.getValueIsAdjusting()) {
				showPreview();
			}
		});

		JPanel listPanel = ToolbarDecorator.createDecorator(list)
				.disableAddAction()
				.disableUpDownActions()
				.setEditAction(button -> rename())
				.setRemoveAction(button -> remove())
				.createPanel();

		JBSplitter splitter = new JBSplitter(false, 0.3f);
		splitter.setFirstComponent(listPanel);
		splitter.setSecondComponent(ScrollPaneFactory.createScrollPane(preview.expressions));
		root = splitter;

		reload(initiallySelectedName);
		if (list.isSelectionEmpty() && !listModel.isEmpty()) {
			list.setSelectedIndex(0);
		}
	}

	@Nullable
	public ReplaceCompositeModel getSelected() {
		return list.getSelectedValue();
	}

	public JComponent getPreferredFocusedComponent() {
		return list;
	}

	public void onSelectionChanged(Runnable listener) {
		list.addListSelectionListener(e -> listener.run());
	}

	public void onDoubleClick(Runnable listener) {
		new DoubleClickListener() {
			@Override
			protected boolean onDoubleClick(@NotNull MouseEvent event) {
				if (getSelected() == null) {
					return false;
				}
				listener.run();
				return true;
			}
		}.installOn(list);
	}

	private void reload(@Nullable String nameToSelect) {
		List<ReplaceCompositeModel> sets = new ArrayList<>(PluginPersistentStateComponent.getInstance().getNamedReplaceSets());
		sets.sort(BY_NAME);
		listModel.replaceAll(sets);
		for (int i = 0; i < sets.size(); i++) {
			if (Objects.equals(sets.get(i).getName(), nameToSelect)) {
				list.setSelectedIndex(i);
				list.ensureIndexIsVisible(i);
				return;
			}
		}
		list.clearSelection();
		showPreview();
	}

	private void showPreview() {
		ReplaceCompositeModel selected = getSelected();
		preview.initModel(selected != null ? selected : new ReplaceCompositeModel());
		preview.expressions.revalidate();
		preview.expressions.repaint();
	}

	private void rename() {
		ReplaceCompositeModel selected = getSelected();
		if (selected == null) {
			return;
		}
		String oldName = selected.getName();
		PluginPersistentStateComponent state = PluginPersistentStateComponent.getInstance();
		String input = Messages.showInputDialog(project, message("replace.saveAs.prompt"),
				message("replace.namedSets.rename.title"), null, oldName, new InputValidator() {
					@Override
					public boolean checkInput(String inputString) {
						String name = StringUtils.trimToNull(inputString);
						return name != null && (name.equals(oldName) || state.findNamedReplaceSet(name) == null);
					}

					@Override
					public boolean canClose(String inputString) {
						return checkInput(inputString);
					}
				});
		if (input == null) {
			return;
		}
		String newName = input.trim();
		if (state.renameNamedReplaceSet(oldName, newName)) {
			reload(newName);
		}
	}

	private void remove() {
		ReplaceCompositeModel selected = getSelected();
		if (selected == null) {
			return;
		}
		int answer = Messages.showYesNoDialog(project, message("replace.namedSets.remove.confirm", selected.getName()),
				message("replace.namedSets.title"), Messages.getQuestionIcon());
		if (answer != Messages.YES) {
			return;
		}
		int index = list.getSelectedIndex();
		PluginPersistentStateComponent.getInstance().removeNamedReplaceSet(selected.getName());
		reload(null);
		if (!listModel.isEmpty()) {
			list.setSelectedIndex(Math.min(index, listModel.getSize() - 1));
		}
	}
}
