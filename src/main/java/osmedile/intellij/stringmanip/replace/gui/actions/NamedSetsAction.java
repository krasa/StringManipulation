package osmedile.intellij.stringmanip.replace.gui.actions;

import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.DumbAwareAction;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.openapi.ui.Messages;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import osmedile.intellij.stringmanip.config.PluginPersistentStateComponent;
import osmedile.intellij.stringmanip.replace.gui.CompositeForm;
import osmedile.intellij.stringmanip.replace.gui.NamedSetsForm;
import osmedile.intellij.stringmanip.replace.gui.ReplaceCompositeModel;

import javax.swing.*;

import static osmedile.intellij.stringmanip.StringManipulationBundle.message;

/**
 * Shows the named replace sets: load, rename, remove.
 */
public class NamedSetsAction extends DumbAwareAction {
	@Override
	public void actionPerformed(@NotNull AnActionEvent e) {
		Project project = e.getProject();
		CompositeForm form = CompositeForm.PANEL.getData(e.getDataContext());
		if (project == null || form == null) {
			return;
		}
		if (PluginPersistentStateComponent.getInstance().getNamedReplaceSets().isEmpty()) {
			Messages.showInfoMessage(project, message("replace.namedSets.empty"), message("replace.namedSets.title"));
			return;
		}

		ReplaceCompositeModel current = form.getModel();
		NamedSetsForm namedSetsForm = new NamedSetsForm(project, current == null ? null : current.getName());
		DialogWrapper dialog = new DialogWrapper(project, false) {
			{
				setTitle(message("replace.namedSets.title"));
				setOKButtonText(message("replace.namedSets.load"));
				init();
				namedSetsForm.onSelectionChanged(() -> setOKActionEnabled(namedSetsForm.getSelected() != null));
				namedSetsForm.onDoubleClick(this::doOKAction);
				setOKActionEnabled(namedSetsForm.getSelected() != null);
			}

			@Nullable
			@Override
			protected String getDimensionServiceKey() {
				return "StringManipulation.NamedReplaceSetsForm";
			}

			@Nullable
			@Override
			protected JComponent createCenterPanel() {
				return namedSetsForm.root;
			}

			@Nullable
			@Override
			public JComponent getPreferredFocusedComponent() {
				return namedSetsForm.getPreferredFocusedComponent();
			}
		};

		if (dialog.showAndGet()) {
			ReplaceCompositeModel selected = namedSetsForm.getSelected();
			if (selected != null) {
				form.addToHistory();
				form.initModel(selected);
			}
		}
	}
}
