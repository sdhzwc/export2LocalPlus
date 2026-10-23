import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.PlatformCoreDataKeys;

import java.awt.Component;
import java.awt.Window;
import javax.swing.SwingUtilities;

/**
 * @author xiaokenai
 */
public class Export2LocalPlusAction extends AnAction {

    @Override
    public void actionPerformed(AnActionEvent e) {
        Export2LocalPlusDialog dialog = new Export2LocalPlusDialog(e);
        Component contextComponent = e.getData(PlatformCoreDataKeys.CONTEXT_COMPONENT);
        Window parentWindow = contextComponent == null
                ? null
                : SwingUtilities.getWindowAncestor(contextComponent);
        dialog.pack();
        dialog.setLocationRelativeTo(parentWindow);
        dialog.setVisible(true);
    }
}
