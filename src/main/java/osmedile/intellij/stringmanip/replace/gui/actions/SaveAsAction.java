package osmedile.intellij.stringmanip.replace.gui.actions;

import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.DumbAwareAction;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.ui.NonEmptyInputValidator;
import org.jetbrains.annotations.NotNull;
import osmedile.intellij.stringmanip.config.PluginPersistentStateComponent;
import osmedile.intellij.stringmanip.replace.gui.CompositeForm;
import osmedile.intellij.stringmanip.replace.gui.ReplaceCompositeModel;

import static osmedile.intellij.stringmanip.StringManipulationBundle.message;

/**
 * Saves the current replace set under a name. Unlike the history, named sets are never evicted.
 */
public class SaveAsAction extends DumbAwareAction {
	@Override
	public void actionPerformed(@NotNull AnActionEvent e) {
		CompositeForm form = CompositeForm.PANEL.getData(e.getDataContext());
		if (form == null) {
			return;
		}
		Project project = e.getProject();
		String title = message("replace.saveAs.title");
		ReplaceCompositeModel model = form.getModel();
		if (model == null || !model.isValid()) {
			Messages.showInfoMessage(project, message("replace.saveAs.nothing"), title);
			return;
		}

		String input = Messages.showInputDialog(project, message("replace.saveAs.prompt"), title, null,
				model.getName(), new NonEmptyInputValidator());
		if (input == null) {
			return;
		}
		String name = input.trim();

		PluginPersistentStateComponent state = PluginPersistentStateComponent.getInstance();
		boolean overwritesOtherSet = !name.equals(model.getName()) && state.findNamedReplaceSet(name) != null;
		if (overwritesOtherSet) {
			int answer = Messages.showYesNoDialog(project, message("replace.saveAs.overwrite", name), title,
					Messages.getQuestionIcon());
			if (answer != Messages.YES) {
				return;
			}
		}
		state.saveNamedReplaceSet(name, model);
		model.setName(name);
	}
}
