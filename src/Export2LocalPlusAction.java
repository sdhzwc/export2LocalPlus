import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.wm.WindowManager;

import java.awt.Window;

/**
 * @author xiaokenai
 */
public class Export2LocalPlusAction extends AnAction {

    @Override
    public void actionPerformed(AnActionEvent e) {
        Export2LocalPlusDialog dialog = new Export2LocalPlusDialog(e);
        Window parentWindow = e.getProject() == null ? null : WindowManager.getInstance().getFrame(e.getProject());
        dialog.pack();
        dialog.setLocationRelativeTo(parentWindow);
        dialog.setVisible(true);
    }
}
