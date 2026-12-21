package com.corionis.els.gui;

import javax.swing.border.*;
import javax.swing.event.*;

import com.corionis.els.Context;
import com.corionis.els.Utils;
import com.corionis.els.gui.browser.BrowserTableModel;
import com.corionis.els.gui.util.RotatedIcon;
import com.corionis.els.gui.util.SmartScroller;
import com.corionis.els.gui.util.TextIcon;
import com.corionis.els.gui.util.VerticalLabel;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.swing.*;
import javax.swing.plaf.basic.BasicLabelUI;
import java.awt.*;
import java.awt.event.*;

/**
 * Navigator graphical user interface main JFrame.
 * <p><br/>
 * This class is primarily the definitions of the GUI. The functional implementations are
 * in the main tab-named related classes.<br/>
 * <br/>
 * Designed with: <br/>
 *  - JFormDesigner: https://www.formdev.com/jformdesigner/doc/ <br/>
 *  - GitHub project: https://github.com/JFormDesigner/FlatLaf <br/>
 * <br/>
 * Uses free components from FormDev: <br/>
 *  - FlatLaf: https://www.formdev.com/flatlaf/ <br/>
 *  - FlatLaf Themes: https://github.com/JFormDesigner/FlatLaf/tree/main/flatlaf-intellij-themes <br/>
 *  - FlatLaf Extras: https://github.com/JFormDesigner/FlatLaf/tree/main/flatlaf-extras <br/>
 * <br/>
 * Downloaded from: <br/>
 *  - https://central.sonatype.com/artifact/com.formdev/flatlaf <br/>
 *  - https://central.sonatype.com/artifact/com.formdev/flatlaf-intellij-themes <br/>
 *  - https://central.sonatype.com/artifact/com.formdev/flatlaf-extras <br/>
 * <br/>
 * See also: <br/>
 * <br/>
 *  Menu icon color:  #3592C4 <br/>
 *  Menu icon size:   14x14 px <br/>
 *  Accent color:     #2675BF  see Preferences <br/>
 * <br/>
 *  Icon source:  https://www.iconsdb.com <br/>
 * <br/>
 *  SVG:  https://freesvgicons.com/ <br/>
 * <br/>
 *  Themes:  https://github.com/JFormDesigner/FlatLaf/tree/main/flatlaf-intellij-themes#themes <br/>
 *
 */
public class MainFrame extends JFrame
{
    private transient Logger logger = LogManager.getLogger("applog");
    private Context context;

    public MainFrame(Context context)
    {
        context.mainFrame = this;
        this.context = context;

        try
        {
            initComponents();
            if (context.cfg.isLoggerView())
                setTitle(context.cfg.getJobName() + " : " + context.cfg.LOGGER_NAME);
            else
                setTitle(context.cfg.NAVIGATOR_NAME);
            setBrowserTabs(-1);

            panelToolbar.setBackground(menuToolbar.getBackground());
            tabbedPaneMain.putClientProperty("JTabbedPane.tabType", "card");
            tabbedPaneNavigatorBottom.putClientProperty("JTabbedPane.tabType", "card");

            // set Back/Forward keys
            buttonBack.setMnemonic(KeyEvent.VK_LEFT);
            buttonForward.setMnemonic(KeyEvent.VK_RIGHT);

            // set Up key and rotate the text
            // http://www.camick.com/java/source/TextIcon.java
            TextIcon t1 = new TextIcon(buttonUp, ">", TextIcon.Layout.HORIZONTAL);
            buttonUp.setText("");
            // http://www.camick.com/java/source/RotatedIcon.java
            RotatedIcon r1 = new RotatedIcon(t1, RotatedIcon.Rotate.UP);
            buttonUp.setIcon(r1);
            buttonUp.setMnemonic(KeyEvent.VK_UP);

            // set the fixed-space font for the logs
            if (Utils.isOsLinux())
                textAreaLog.setFont(new Font("Courier 10 Pitch", Font.PLAIN, 13));
            else
                textAreaLog.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
            textAreaLog.setDisabledTextColor(tabbedPaneMain.getForeground());

            // add smart scroll to the logs
            // https://tips4java.wordpress.com/2013/03/03/smart-scrolling/
            new SmartScroller(scrollPaneLog);

            // Change default JOptionPanel button names based on the locale
            // TODO add tool tip text & mnemonic
            UIManager.put("OptionPane.cancelButtonText", context.cfg.gs("Z.cancel"));
            // TODO add all the FileChooser buttons
            UIManager.put("FileChooser.openButtonText", context.cfg.gs("Z.open"));
            UIManager.put("FileChooser.cancelButtonText", context.cfg.gs("Z.cancel"));
            UIManager.put("OptionPane.noButtonText", context.cfg.gs("Z.no"));
            UIManager.put("OptionPane.okButtonText", context.cfg.gs("Z.ok"));
            UIManager.put("OptionPane.yesButtonText", context.cfg.gs("Z.yes"));

            if (Utils.isOsMac())
            {
                menuItemCopy.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_C, KeyEvent.META_DOWN_MASK));
                menuItemCut.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_X, KeyEvent.META_DOWN_MASK));
                menuItemPaste.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_V, KeyEvent.META_DOWN_MASK));
                menuItemFind.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F, KeyEvent.META_DOWN_MASK));
                menuItemTouch.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_T, KeyEvent.META_DOWN_MASK));
                menuItemWordWrap.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_R, KeyEvent.META_DOWN_MASK));

                popupMenuItemCopy.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_C, KeyEvent.META_DOWN_MASK));
                popupMenuItemCut.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_X, KeyEvent.META_DOWN_MASK));
                popupMenuItemPaste.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_V, KeyEvent.META_DOWN_MASK));
                popupMenuItemFind.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F, KeyEvent.META_DOWN_MASK));
                popupMenuItemTouch.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_T, KeyEvent.META_DOWN_MASK));
            }

            ToolTipManager.sharedInstance().setDismissDelay(30000);
        }
        catch(Exception ex)
        {
            logger.error(Utils.getStackTrace(ex));
            context.fault = true;
        }
    }

    /**
     * Check the various dialogs for its change flag
     *
     * @return True if changes are pending
     */
    private boolean changesCheckAll()
    {
        boolean changes = false;
        if (context.libraries != null && context.libraries.checkForChanges())
            changes =  true;
        else if (context.navigator.dialogArchiver != null && context.navigator.dialogArchiver.checkForChanges())
            changes =  true;
        else if (context.navigator.dialogCleanup != null && context.navigator.dialogCleanup.checkForChanges())
            changes =  true;
        else if (context.navigator.dialogEmail != null && context.navigator.dialogEmail.checkForChanges())
            changes =  true;
        else if (context.navigator.dialogHints != null && context.navigator.dialogHints.checkForChanges())
            changes =  true;
        else if (context.navigator.dialogJobs != null && context.navigator.dialogJobs.checkForChanges())
            changes =  true;
        else if (context.navigator.dialogJunkRemover != null && context.navigator.dialogJunkRemover.checkForChanges())
            changes =  true;
        else if (context.navigator.dialogOperations != null && context.navigator.dialogOperations.checkForChanges())
            changes =  true;
        else if (context.navigator.dialogRenamer != null && context.navigator.dialogRenamer.checkForChanges())
            changes =  true;
        else if (context.navigator.dialogSleep != null && context.navigator.dialogSleep.checkForChanges())
            changes =  true;
        else if (context.navigator.dialogTemplates != null && context.navigator.dialogTemplates.checkForChanges())
            changes =  true;
        else if (context.navigator.fileeditor != null && context.navigator.fileeditor.checkForChanges())
            changes =  true;
        return changes;
    }

    /**
     * Go to a dialog if its changes are pending
     */
    private void changesGotoUnsaved()
    {
        if (context.libraries != null && context.libraries.checkForChanges())
        {
            context.mainFrame.tabbedPaneMain.setSelectedIndex(1);
            context.mainFrame.saveButton.requestFocus();
        }
        else if (context.navigator.dialogArchiver != null && context.navigator.dialogArchiver.checkForChanges())
        {
            context.navigator.dialogArchiver.setVisible(true);
            context.navigator.dialogArchiver.toFront();
            context.navigator.dialogArchiver.requestFocus();
            context.navigator.dialogArchiver.saveButton.requestFocus();
        }
        else if (context.navigator.dialogCleanup != null && context.navigator.dialogCleanup.checkForChanges())
        {
            context.navigator.dialogCleanup.setVisible(true);
            context.navigator.dialogCleanup.toFront();
            context.navigator.dialogCleanup.requestFocus();
            context.navigator.dialogCleanup.saveButton.requestFocus();
        }
        else if (context.navigator.dialogEmail != null && context.navigator.dialogEmail.checkForChanges())
        {
            context.navigator.dialogEmail.setVisible(true);
            context.navigator.dialogEmail.toFront();
            context.navigator.dialogEmail.requestFocus();
            context.navigator.dialogEmail.saveButton.requestFocus();
        }
        else if (context.navigator.dialogHints != null && context.navigator.dialogHints.checkForChanges())
        {
            context.navigator.dialogHints.setVisible(true);
            context.navigator.dialogHints.toFront();
            context.navigator.dialogHints.requestFocus();
            context.navigator.dialogHints.okButton.requestFocus();
        }
        else if (context.navigator.dialogJobs != null && context.navigator.dialogJobs.checkForChanges())
        {
            context.navigator.dialogJobs.setVisible(true);
            context.navigator.dialogJobs.toFront();
            context.navigator.dialogJobs.requestFocus();
            context.navigator.dialogJobs.saveButton.requestFocus();
        }
        else if (context.navigator.dialogJunkRemover != null && context.navigator.dialogJunkRemover.checkForChanges())
        {
            context.navigator.dialogJunkRemover.setVisible(true);
            context.navigator.dialogJunkRemover.toFront();
            context.navigator.dialogJunkRemover.requestFocus();
            context.navigator.dialogJunkRemover.saveButton.requestFocus();
        }
        else if (context.navigator.dialogOperations != null && context.navigator.dialogOperations.checkForChanges())
        {
            context.navigator.dialogOperations.setVisible(true);
            context.navigator.dialogOperations.toFront();
            context.navigator.dialogOperations.requestFocus();
            context.navigator.dialogOperations.buttonOperationSave.requestFocus();
        }
        else if (context.navigator.dialogRenamer != null && context.navigator.dialogRenamer.checkForChanges())
        {
            context.navigator.dialogRenamer.setVisible(true);
            context.navigator.dialogRenamer.toFront();
            context.navigator.dialogRenamer.requestFocus();
            context.navigator.dialogRenamer.saveButton.requestFocus();
        }
        else if (context.navigator.dialogSleep != null && context.navigator.dialogSleep.checkForChanges())
        {
            context.navigator.dialogSleep.setVisible(true);
            context.navigator.dialogSleep.toFront();
            context.navigator.dialogSleep.requestFocus();
            context.navigator.dialogSleep.saveButton.requestFocus();
        }
        else if (context.navigator.dialogTemplates != null && context.navigator.dialogTemplates.checkForChanges())
        {
            context.navigator.dialogTemplates.setVisible(true);
            context.navigator.dialogTemplates.toFront();
            context.navigator.dialogTemplates.requestFocus();
            context.navigator.dialogTemplates.okButton.requestFocus();
        }
        else if (context.navigator.fileeditor != null && context.navigator.fileeditor.checkForChanges())
        {
            context.navigator.fileeditor.setVisible(true);
            context.navigator.fileeditor.toFront();
            context.navigator.fileeditor.requestFocus();
            context.navigator.fileeditor.okButton.requestFocus();
        }
    }

    /**
     * Set the browser tabs orientation and labels
     *
     * @param tabPlacementIndex
     */
    public void setBrowserTabs(int tabPlacementIndex)
    {
        int tabPlacement;
        if (tabPlacementIndex < 0)
        {
            tabPlacement = context.preferences.getTabPlacement();
            tabPlacementIndex = context.preferences.getTabPlacementIndex();
        }
        else
            tabPlacement = context.preferences.getTabPlacement(tabPlacementIndex);

        tabbedPaneBrowserOne.setTabPlacement(tabPlacement);
        tabbedPaneBrowserTwo.setTabPlacement(tabPlacement);

        if (tabPlacementIndex == 1 || tabPlacementIndex == 3) // left or right, rotate
        {
            // change browser tabs orientation to vertical
            JLabel label = new JLabel(context.cfg.gs("Navigator.panel.CollectionOne.tab.title"));
            label.setUI(new VerticalLabel(tabPlacementIndex == 3));
            tabbedPaneBrowserOne.setTabComponentAt(0, label);
            //
            label = new JLabel(context.cfg.gs("Navigator.panel.SystemOne.tab.title"));
            label.setUI(new VerticalLabel(tabPlacementIndex == 3));
            tabbedPaneBrowserOne.setTabComponentAt(1, label);

            label = new JLabel(context.cfg.gs("Navigator.panel.CollectionTwo.tab.title"));
            label.setUI(new VerticalLabel(tabPlacementIndex == 3));
            tabbedPaneBrowserTwo.setTabComponentAt(0, label);
            //
            if (tabbedPaneBrowserTwo.getTabCount() > 1)
            {
                label = new JLabel(context.cfg.gs("Navigator.panel.SystemTwo.tab.title"));
                label.setUI(new VerticalLabel(tabPlacementIndex == 3));
                tabbedPaneBrowserTwo.setTabComponentAt(1, label);
            }
        }
        else // top or bottom
        {
            // change browser tabs orientation to horizontal
            JLabel label = new JLabel(context.cfg.gs("Navigator.panel.CollectionOne.tab.title"));
            label.setUI(new BasicLabelUI());
            tabbedPaneBrowserOne.setTabComponentAt(0, label);
            //
            label = new JLabel(context.cfg.gs("Navigator.panel.SystemOne.tab.title"));
            label.setUI(new BasicLabelUI());
            tabbedPaneBrowserOne.setTabComponentAt(1, label);

            label = new JLabel(context.cfg.gs("Navigator.panel.CollectionTwo.tab.title"));
            label.setUI(new BasicLabelUI());
            tabbedPaneBrowserTwo.setTabComponentAt(0, label);
            //
            if (tabbedPaneBrowserTwo.getTabCount() > 1)
            {
                label = new JLabel(context.cfg.gs("Navigator.panel.SystemTwo.tab.title"));
                label.setUI(new BasicLabelUI());
                tabbedPaneBrowserTwo.setTabComponentAt(1, label);
            }
        }
    }

    /**
     * Window closing event handler
     *
     * @param e
     */
    private void thisWindowClosing(WindowEvent e)
    {
        if (verifyClose())
            context.navigator.stop();
    }

    /**
     * Check for pending changes and prompt user accordingly
     *
     * @return True if no pending changes and user approves close
     */
    public boolean verifyClose()
    {
        if (changesCheckAll())
        {
            int r = JOptionPane.showConfirmDialog(context.mainFrame,
                    context.cfg.gs("MainFrame.unsaved.changes.are.you.sure"),
                    context.cfg.getNavigatorName(), JOptionPane.YES_NO_OPTION);
            if (r == JOptionPane.NO_OPTION || r == JOptionPane.CANCEL_OPTION)
            {
                changesGotoUnsaved();
                return false;
            }
        }

        if (context.browser.navTransferHandler.getTransferWorker() != null &&
                context.browser.navTransferHandler.getTransferWorker().isRunning())
        {
            int r = JOptionPane.showConfirmDialog(context.mainFrame,
                    context.cfg.gs("MainFrame.transfers.are.active.are.you.sure"),
                    context.cfg.getNavigatorName(), JOptionPane.YES_NO_OPTION);
            if (r == JOptionPane.NO_OPTION || r == JOptionPane.CANCEL_OPTION)
                return false;

            logger.warn(context.cfg.gs("MainFrame.cancelling.transfers.as.requested"));
            context.browser.navTransferHandler.getTransferWorker().cancel(true);
            context.fault = true;
        }

        if (context.navigator.isWorkerRunning())
        {
            int r = JOptionPane.showConfirmDialog(context.mainFrame,
                    context.cfg.gs("MainFrame.job.running.are.you.sure"),
                    context.cfg.getNavigatorName(), JOptionPane.YES_NO_OPTION);
            if (r == JOptionPane.NO_OPTION || r == JOptionPane.CANCEL_OPTION)
            {
                return false;
            }
        }

        return true;
    }

    private void cardShown(ComponentEvent e)
    {
        context.libraries.cardShown(e);
    }

    /**
     * Enable/disable menu options depending on which tab is selected
     *
     * @param e
     */
    private void tabbedPaneMainStateChanged(ChangeEvent e)
    {
        labelStatusMiddle.setText("<html><body>&nbsp;</body></html>");
        int index = tabbedPaneMain.getSelectedIndex();
        if (index == 0)
        {
            boolean sense = context.navigator != null && context.navigator.isWorkerRunning() ? false : true;
            context.mainFrame.menuItemCopy.setEnabled(sense);
            context.mainFrame.menuItemCut.setEnabled(sense);
            context.mainFrame.menuItemPaste.setEnabled(sense);
            context.mainFrame.menuItemDelete.setEnabled(sense);
            context.mainFrame.menuItemNewFolder.setEnabled(sense);
            context.mainFrame.menuItemRename.setEnabled(sense);
            context.mainFrame.menuItemTouch.setEnabled(sense);
            context.mainFrame.menuItemFind.setEnabled(sense);
            context.mainFrame.menuItemFindNext.setEnabled(sense);
            context.mainFrame.menuItemRefresh.setEnabled(sense);
            context.mainFrame.radioButtonAutoRefresh.setEnabled(sense);
            context.mainFrame.menuItemShowHidden.setEnabled(sense);
            context.mainFrame.menuItemWordWrap.setEnabled(sense);

            context.mainFrame.menuTbCopy.setEnabled(sense);
            context.mainFrame.menuTbCut.setEnabled(sense);
            context.mainFrame.menuTbPaste.setEnabled(sense);
            context.mainFrame.menuTbDelete.setEnabled(sense);
            context.mainFrame.menuTbNewFolder.setEnabled(sense);
            context.mainFrame.menuTbRefresh.setEnabled(sense);

            int size;
            int tab;
            if (!context.cfg.isLoggerView())
            {
                tab = tabbedPaneBrowserOne.getSelectedIndex();
                if (tab == 0)
                    size = tableCollectionOne.getRowCount();
                else
                    size = tableSystemOne.getRowCount();
                if (size == 0)
                    labelStatusLeft.setText("<html><body>&nbsp;</body></html>");
                else
                    labelStatusLeft.setText(Utils.formatInteger(size) + " " +
                            context.cfg.gs("Z.publisher") +
                            (size > 1 ? context.cfg.gs("NavTreeNode.items") : context.cfg.gs("NavTreeNode.item")));
            }
            else
                labelStatusLeft.setText("<html><body>&nbsp;</body></html>");

            labelStatusMiddle.setText("<html><body>&nbsp;</body></html>");

            if (!context.cfg.isLoggerView())
            {
                tab = tabbedPaneBrowserTwo.getSelectedIndex();
                if (tab == 0)
                    size = tableCollectionTwo.getRowCount();
                else
                    size = tableSystemTwo.getRowCount();
                if (size == 0)
                    labelStatusRight.setText("<html><body>&nbsp;</body></html>");
                else
                    labelStatusRight.setText(Utils.formatInteger(size) + " " +
                            context.cfg.gs("Z.subscriber") +
                            (size > 1 ? context.cfg.gs("NavTreeNode.items") : context.cfg.gs("NavTreeNode.item")));
            }
            else
                labelStatusRight.setText("<html><body>&nbsp;</body></html>");

            if (context.browser != null && sense == true)
                context.browser.selectPanelNumber(context.browser.lastPanelNumber);
        }
        else if (index == 1)
        {
            context.libraries.tabbedPaneLibrarySpacesStateChanged(null);

            context.mainFrame.menuItemCopy.setEnabled(false);
            context.mainFrame.menuItemCut.setEnabled(false);
            context.mainFrame.menuItemPaste.setEnabled(false);
            context.mainFrame.menuItemDelete.setEnabled(false);
            context.mainFrame.menuItemNewFolder.setEnabled(false);
            context.mainFrame.menuItemRename.setEnabled(false);
            context.mainFrame.menuItemTouch.setEnabled(false);
            context.mainFrame.menuItemFind.setEnabled(false);
            context.mainFrame.menuItemFindNext.setEnabled(false);
            context.mainFrame.menuItemRefresh.setEnabled(false);
            context.mainFrame.radioButtonAutoRefresh.setEnabled(false);
            context.mainFrame.menuItemShowHidden.setEnabled(false);
            context.mainFrame.menuItemWordWrap.setEnabled(false);

            context.mainFrame.menuTbCopy.setEnabled(false);
            context.mainFrame.menuTbCut.setEnabled(false);
            context.mainFrame.menuTbPaste.setEnabled(false);
            context.mainFrame.menuTbDelete.setEnabled(false);
            context.mainFrame.menuTbNewFolder.setEnabled(false);
            context.mainFrame.menuTbRefresh.setEnabled(false);

            labelStatusLeft.setText("");
            labelStatusMiddle.setText("<html><body>&nbsp;</body></html>");
            labelStatusRight.setText("");

            if (context.browser != null)
                context.libraries.selectLastTab();
        }
    }

  // ================================================================================================================

    // <editor-fold desc="Generated code (Fold)">
    // @formatter:off
    //
    private void initComponents()
    {
        // JFormDesigner - Component initialization - DO NOT MODIFY  //GEN-BEGIN:initComponents
        menuBarMain = new JMenuBar();
        menuFile = new JMenu();
        menuItemOpenPublisher = new JMenuItem();
        menuItemOpenSubscriber = new JMenuItem();
        menuItemOpenHintKeys = new JMenuItem();
        menuItemOpenHintTracking = new JMenuItem();
        menuItemClose = new JMenu();
        menuItemClosePublisher = new JMenuItem();
        menuItemCloseSubscriber = new JMenuItem();
        menuItemCloseHintKeys = new JMenuItem();
        menuItemCloseHintTracking = new JMenuItem();
        menuItemGenerate = new JMenuItem();
        menuItemSaveLayout = new JMenuItem();
        menuItemQuitTerminate = new JMenuItem();
        menuItemFileQuit = new JMenuItem();
        menuEdit = new JMenu();
        menuItemCopy = new JMenuItem();
        menuItemCut = new JMenuItem();
        menuItemPaste = new JMenuItem();
        menuItemDelete = new JMenuItem();
        menuItemNewFolder = new JMenuItem();
        menuItemRename = new JMenuItem();
        menuItemTouch = new JMenuItem();
        menuItemFind = new JMenuItem();
        menuItemFindNext = new JMenuItem();
        menuView = new JMenu();
        menuItemProgress = new JMenuItem();
        menuItemRefresh = new JMenuItem();
        radioButtonAutoRefresh = new JCheckBoxMenuItem();
        menuItemShowHidden = new JCheckBoxMenuItem();
        menuItemShowNavigation = new JCheckBoxMenuItem();
        menuItemShowToolbar = new JCheckBoxMenuItem();
        menuItemWordWrap = new JCheckBoxMenuItem();
        menuBookmarks = new JMenu();
        menuItemAddBookmark = new JMenuItem();
        menuItemBookmarksDelete = new JMenuItem();
        menuTools = new JMenu();
        menuItemDuplicates = new JMenuItem();
        menuItemEmptyFinder = new JMenuItem();
        menuItemArchiver = new JMenuItem();
        menuItemCleanup = new JMenuItem();
        menuItemJunk = new JMenuItem();
        menuItemOperations = new JMenuItem();
        menuItemRenamer = new JMenuItem();
        menuItemSleep = new JMenuItem();
        menuItemExternalTools = new JMenuItem();
        menuItemPlexGenerator = new JMenuItem();
        menuJobs = new JMenu();
        menuItemJobsManage = new JMenuItem();
        menuSystem = new JMenu();
        menuItemHints = new JMenuItem();
        menuItemBlacklist = new JMenuItem();
        menuItemWhitelist = new JMenuItem();
        menuItemAuthKeys = new JMenuItem();
        menuItemHintKeys = new JMenuItem();
        menuItemEmail = new JMenuItem();
        menuItemTemplates = new JMenuItem();
        menuItemSettings = new JMenuItem();
        menuWindows = new JMenu();
        menuItemMaximize = new JMenuItem();
        menuItemMinimize = new JMenuItem();
        menuItemRestore = new JMenuItem();
        menuItemResetDialogs = new JMenuItem();
        menuItemSplitHorizontal = new JMenuItem();
        menuItemSplitVertical = new JMenuItem();
        menuHelp = new JMenu();
        menuItemControls = new JMenuItem();
        menuItemGettingStarted = new JMenuItem();
        menuItemWebSite = new JMenuItem();
        menuItemDiscussions = new JMenuItem();
        menuItemDocumentation = new JMenuItem();
        menuItemGitHubProject = new JMenuItem();
        menuItemIssue = new JMenuItem();
        menuItemChangelist = new JMenuItem();
        menuItemReleaseNotes = new JMenuItem();
        menuItemUpdates = new JMenuItem();
        menuItemAbout = new JMenuItem();
        panelAlertsMenu = new JPanel();
        labelAlertBlankMenu = new JLabel();
        labelAlertHintsMenu = new JLabel();
        labelAlertUpdateMenu = new JLabel();
        buttonHintTrackingMenu = new JButton();
        labelUserMenu = new JLabel();
        panelMain = new JPanel();
        panelToolbar = new JPanel();
        menuToolbar = new JMenuBar();
        menuTbCopy = new JButton();
        menuTbCut = new JButton();
        menuTbPaste = new JButton();
        menuTbDelete = new JButton();
        menuTbNewFolder = new JButton();
        menuTbRefresh = new JButton();
        panelAlertsToolbar = new JPanel();
        labelAlertBlankToolbar = new JLabel();
        labelAlertHintsToolbar = new JLabel();
        labelAlertUpdateToolbar = new JLabel();
        buttonHintTrackingToolbar = new JButton();
        labelUserToolbar = new JLabel();
        vSpacer5 = new JPanel(null);
        tabbedPaneMain = new JTabbedPane();
        splitPaneBrowser = new JSplitPane();
        panelBrowserTop = new JPanel();
        panelLocationAndButtons = new JPanel();
        panelLocationAndTracker = new JPanel();
        vSpacer1 = new JPanel(null);
        panelLocation = new JPanel();
        panelLocationLeft = new JPanel();
        buttonBack = new JButton();
        buttonForward = new JButton();
        buttonUp = new JButton();
        textFieldLocation = new JTextField();
        hSpacer1 = new JPanel(null);
        panelHintTracking = new JPanel();
        buttonHintTracking = new JButton();
        hSpacer2 = new JPanel(null);
        vSpacer2 = new JPanel(null);
        splitPaneTwoBrowsers = new JSplitPane();
        tabbedPaneBrowserOne = new JTabbedPane();
        panelCollectionOne = new JPanel();
        splitPaneCollectionOne = new JSplitPane();
        scrollPaneTreeCollectionOne = new JScrollPane();
        treeCollectionOne = new JTree();
        scrollPaneTableCollectionOne = new JScrollPane();
        tableCollectionOne = new JTable();
        panelSystemOne = new JPanel();
        splitPaneSystemOne = new JSplitPane();
        scrollPaneTreeSystemOne = new JScrollPane();
        treeSystemOne = new JTree();
        scrollPaneTableSystemOne = new JScrollPane();
        tableSystemOne = new JTable();
        tabbedPaneBrowserTwo = new JTabbedPane();
        panelCollectionTwo = new JPanel();
        splitPaneCollectionTwo = new JSplitPane();
        scrollPaneTreeCollectionTwo = new JScrollPane();
        treeCollectionTwo = new JTree();
        scrollPaneTableCollectionTwo = new JScrollPane();
        tableCollectionTwo = new JTable();
        panelSystemTwo = new JPanel();
        splitPaneSystemTwo = new JSplitPane();
        scrollPaneTreeSystemTwo = new JScrollPane();
        treeSystemTwo = new JTree();
        scrollPaneTableSystemTwo = new JScrollPane();
        tableSystemTwo = new JTable();
        tabbedPaneNavigatorBottom = new JTabbedPane();
        scrollPaneLog = new JScrollPane();
        textAreaLog = new JTextArea();
        scrollPaneProperties = new JScrollPane();
        textAreaProperties = new JEditorPane();
        panelLibraries = new JPanel();
        panelLibsTop = new JPanel();
        panelTopButtons = new JPanel();
        hSpacer7 = new JPanel(null);
        buttonNew = new JButton();
        buttonCopy = new JButton();
        buttonDelete = new JButton();
        hSpacer10 = new JPanel(null);
        dynamicLabel = new JLabel();
        panelHelp = new JPanel();
        labelLibrariesHelp = new JLabel();
        splitPaneLibs = new JSplitPane();
        scrollPaneConfig = new JScrollPane();
        librariesConfigItems = new JTable();
        panelOptions = new JPanel();
        panelControls = new JPanel();
        topType = new JPanel();
        vSpacer0 = new JPanel(null);
        panelLibraryType = new JPanel();
        hSpacer3 = new JPanel(null);
        labelLibaryType = new JLabel();
        panelCardBox = new JPanel();
        vSpacer3 = new JPanel(null);
        separator13 = new JSeparator();
        vSpacer4 = new JPanel(null);
        tabbedPaneLibrarySpaces = new JTabbedPane();
        scrollPaneGeneral = new JScrollPane();
        generalOptions = new JPanel();
        panelGettingStartedCard = new JPanel();
        labelOperationGettingStarted = new JLabel();
        panelLibraryCard = new JPanel();
        hSpacer4 = new JPanel(null);
        hSpacer6 = new JPanel(null);
        vSpacer6 = new JPanel(null);
        hSpacer5 = new JPanel(null);
        label1 = new JLabel();
        textFieldPath = new JTextField();
        labelKey = new JLabel();
        textFieldKey = new JTextField();
        vSpacer33 = new JPanel(null);
        buttonLibraryGenerateKey = new JButton();
        labelHost = new JLabel();
        textFieldHost = new JTextField();
        vSpacer34 = new JPanel(null);
        labelListen = new JLabel();
        textFieldListen = new JTextField();
        vSpacer35 = new JPanel(null);
        labelTimeout = new JLabel();
        textFieldTimeout = new JTextField();
        vSpacer36 = new JPanel(null);
        labelFlavor = new JLabel();
        comboBoxFlavor = new JComboBox<>();
        vSpacer37 = new JPanel(null);
        labelCase = new JLabel();
        checkBoxCase = new JCheckBox();
        vSpacer38 = new JPanel(null);
        labelTempDated = new JLabel();
        checkBoxTempDated = new JCheckBox();
        vSpacer42 = new JPanel(null);
        labelTempLocation = new JLabel();
        textFieldTempLocation = new JTextField();
        vSpacer39 = new JPanel(null);
        buttonLibrarySelectTempLocation = new JButton();
        labelTerminalAllosed = new JLabel();
        checkBoxTerminalAllowed = new JCheckBox();
        vSpacer40 = new JPanel(null);
        labelIgnores = new JLabel();
        panelLibrariesIgnorePatternsBox = new JPanel();
        scrollPaneLibrariesIgnorePatterns = new JScrollPane();
        listLibrariesIgnorePatterns = new JList<>();
        panelLibrariesIgnorePatternsButtons = new JPanel();
        buttonLibrariesAddIgnore = new JButton();
        buttonLibrariesRemoveIgnore = new JButton();
        vSpacer41 = new JPanel(null);
        labelEmailAddr = new JLabel();
        textFieldEmailAddr = new JTextField();
        vSpacer44 = new JPanel(null);
        labelMismatches = new JLabel();
        checkBoxMismatches = new JCheckBox();
        labelFormat = new JLabel();
        comboBoxFormat = new JComboBox<>();
        vSpacer43 = new JPanel(null);
        labelWhatsNew = new JLabel();
        checkBoxWhatsNew = new JCheckBox();
        labelSkipOffline = new JLabel();
        checkBoxSkipOffline = new JCheckBox();
        panelXCard = new JPanel();
        panelYCard = new JPanel();
        locationsTab = new JPanel();
        scrollPaneLocations = new JScrollPane();
        tableLocations = new JTable();
        panelLocButtons = new JPanel();
        buttonAddLocation = new JButton();
        buttonRemoveLocation = new JButton();
        bibliographyTab = new JPanel();
        splitPanelBiblio = new JSplitPane();
        panelBiblioLibraries = new JPanel();
        panelHeader = new JPanel();
        labelLibraries = new JLabel();
        labelMatchDates = new JLabel();
        scrollPaneBiblioLibraries = new JScrollPane();
        tableBiblioLibraries = new JTable();
        panelSources = new JPanel();
        panelSourcesTop = new JPanel();
        labelSpacer42 = new JLabel();
        labelSources = new JLabel();
        scrollPaneSources = new JScrollPane();
        listSources = new JList();
        panelSourceButtons = new JPanel();
        buttonAddSource = new JButton();
        buttonAddMultiSource = new JButton();
        buttonUpSource = new JButton();
        buttonDownSource = new JButton();
        buttonRemoveSource = new JButton();
        panelBiblioButtons = new JPanel();
        buttonAddLibrary = new JButton();
        buttonRemoveLibrary = new JButton();
        userTab = new JPanel();
        panelUserOptions = new JPanel();
        hSpacer11 = new JPanel(null);
        hSpacer13 = new JPanel(null);
        labelUserName = new JLabel();
        textFieldUserName = new JTextField();
        buttonInviteUser = new JButton();
        labelUserType = new JLabel();
        comboBoxUserType = new JComboBox();
        labelUserLibraries = new JLabel();
        comboBoxLibraries = new JComboBox();
        buttonAddUserLibrary = new JButton();
        buttonDeleteUserLibrary = new JButton();
        buttonUpdateUserLibrary = new JButton();
        labelGrants = new JLabel();
        scrollPaneGrants = new JScrollPane();
        tableGrants = new JTable();
        panelUserBottom = new JPanel();
        labelUserCounts = new JLabel();
        panelUsertButtons = new JPanel();
        buttonReadAll = new JButton();
        buttonWriteAll = new JButton();
        hSpacer12 = new JPanel(null);
        buttonBarLibs = new JPanel();
        saveButton = new JButton();
        cancelButton = new JButton();
        vSpacer7 = new JPanel(null);
        hSpacer8 = new JPanel(null);
        hSpacer9 = new JPanel(null);
        panelStatus = new JPanel();
        labelStatusLeft = new JLabel();
        labelStatusMiddle = new JLabel();
        labelStatusRight = new JLabel();
        popupMenuBrowser = new JPopupMenu();
        popupMenuItemRefresh = new JMenuItem();
        popupMenuItemCopy = new JMenuItem();
        popupMenuItemCut = new JMenuItem();
        popupMenuItemPaste = new JMenuItem();
        popupMenuItemDelete = new JMenuItem();
        popupMenuItemNewFolder = new JMenuItem();
        popupMenuItemRename = new JMenuItem();
        popupMenuItemTouch = new JMenuItem();
        popupMenuLog = new JPopupMenu();
        popupMenuItemFindNext = new JMenuItem();
        popupMenuItemFind = new JMenuItem();
        popupMenuItemTop = new JMenuItem();
        popupMenuItemBottom = new JMenuItem();
        popupMenuItemClear = new JMenuItem();
        popupCheckBoxMenuItemWordWrap = new JCheckBoxMenuItem();

        //======== this ========
        tableCollectionOne.setModel(new BrowserTableModel(context));
        tableSystemOne.setModel(new BrowserTableModel(context));
        tableCollectionTwo.setModel(new BrowserTableModel(context));
        tableSystemTwo.setModel(new BrowserTableModel(context));

        setMinimumSize(new Dimension(100, 100));
        setIconImage(new ImageIcon(getClass().getResource("/els-logo-98px.png")).getImage());
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        setLocationByPlatform(true);
        setTitle("Corionis ELS Navigator");
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                thisWindowClosing(e);
            }
        });
        var contentPane = getContentPane();
        contentPane.setLayout(new BorderLayout(0, 2));

        //======== menuBarMain ========
        {

            //======== menuFile ========
            {
                menuFile.setText(context.cfg.gs("Navigator.menu.File.text"));
                menuFile.setMnemonic(context.cfg.gs("Navigator.menu.File.mnemonic").charAt(0));

                //---- menuItemOpenPublisher ----
                menuItemOpenPublisher.setText(context.cfg.gs("Navigator.menu.OpenPublisher.text"));
                menuItemOpenPublisher.setMnemonic(context.cfg.gs("Navigator.menu.OpenPublisher.mnemonic").charAt(0));
                menuItemOpenPublisher.setDisplayedMnemonicIndex(5);
                menuItemOpenPublisher.setIcon(new ImageIcon(getClass().getResource("/open-publisher.png")));
                menuFile.add(menuItemOpenPublisher);

                //---- menuItemOpenSubscriber ----
                menuItemOpenSubscriber.setText(context.cfg.gs("Navigator.menu.OpenSubscriber.text"));
                menuItemOpenSubscriber.setMnemonic(context.cfg.gs("Navigator.menu.OpenSubscriber.mnemonic").charAt(0));
                menuItemOpenSubscriber.setIcon(new ImageIcon(getClass().getResource("/open-subscriber.png")));
                menuFile.add(menuItemOpenSubscriber);

                //---- menuItemOpenHintKeys ----
                menuItemOpenHintKeys.setText(context.cfg.gs("Navigator.menu.OpenHintKeys.text"));
                menuItemOpenHintKeys.setMnemonic(context.cfg.gs("Navigator.menu.OpenHintKeys.mnemonic").charAt(0));
                menuItemOpenHintKeys.setIcon(new ImageIcon(getClass().getResource("/open-hint-keys.png")));
                menuFile.add(menuItemOpenHintKeys);

                //---- menuItemOpenHintTracking ----
                menuItemOpenHintTracking.setText(context.cfg.gs("Navigator.menuItemOpenHintTracking.text"));
                menuItemOpenHintTracking.setMnemonic(context.cfg.gs("Navigator.menuItemOpenHintTracking.mnemonic_2").charAt(0));
                menuItemOpenHintTracking.setDisplayedMnemonicIndex(Integer.parseInt(context.cfg.gs("Navigator.menuItemOpenHintTracking.displayedMnemonicIndex")));
                menuItemOpenHintTracking.setIcon(new ImageIcon(getClass().getResource("/open-hint-tracking.png")));
                menuFile.add(menuItemOpenHintTracking);
                menuFile.addSeparator();

                //======== menuItemClose ========
                {
                    menuItemClose.setText(context.cfg.gs("Navigator.menuItemClose.text"));
                    menuItemClose.setIcon(new ImageIcon(getClass().getResource("/close.png")));
                    menuItemClose.setMnemonic(context.cfg.gs("Navigator.menuItemClose.mnemonic").charAt(0));

                    //---- menuItemClosePublisher ----
                    menuItemClosePublisher.setText(context.cfg.gs("Navigator.menuItemClosePublisher.text"));
                    menuItemClosePublisher.setMnemonic(context.cfg.gs("Navigator.menuItemClosePublisher.mnemonic").charAt(0));
                    menuItemClose.add(menuItemClosePublisher);

                    //---- menuItemCloseSubscriber ----
                    menuItemCloseSubscriber.setText(context.cfg.gs("Navigator.menuItemCloseSubscriber.text"));
                    menuItemCloseSubscriber.setMnemonic(context.cfg.gs("Navigator.menuItemCloseSubscriber.mnemonic").charAt(0));
                    menuItemClose.add(menuItemCloseSubscriber);

                    //---- menuItemCloseHintKeys ----
                    menuItemCloseHintKeys.setText(context.cfg.gs("Navigator.menuItemCloseHintKeys.text"));
                    menuItemCloseHintKeys.setMnemonic(context.cfg.gs("Navigator.menuItemCloseHintKeys.mnemonic").charAt(0));
                    menuItemClose.add(menuItemCloseHintKeys);

                    //---- menuItemCloseHintTracking ----
                    menuItemCloseHintTracking.setText(context.cfg.gs("Navigator.menuItemCloseHintTracking.text"));
                    menuItemCloseHintTracking.setMnemonic(context.cfg.gs("Navigator.menuItemCloseHintTracking.mnemonic").charAt(0));
                    menuItemCloseHintTracking.setDisplayedMnemonicIndex(Integer.parseInt(context.cfg.gs("Navigator.menuItemCloseHintTracking.displayedMnemonicIndex")));
                    menuItemClose.add(menuItemCloseHintTracking);
                }
                menuFile.add(menuItemClose);
                menuFile.addSeparator();

                //---- menuItemGenerate ----
                menuItemGenerate.setText(context.cfg.gs("Navigator.menuItemGenerate.text"));
                menuItemGenerate.setMnemonic(context.cfg.gs("Navigator.menuItemGenerate.mnemonic").charAt(0));
                menuItemGenerate.setIcon(new ImageIcon(getClass().getResource("/generate.png")));
                menuFile.add(menuItemGenerate);

                //---- menuItemSaveLayout ----
                menuItemSaveLayout.setText(context.cfg.gs("Navigator.menu.SaveLayout.text"));
                menuItemSaveLayout.setMnemonic(context.cfg.gs("Navigator.menu.SaveLayout.mnemonic_3").charAt(0));
                menuItemSaveLayout.setIcon(new ImageIcon(getClass().getResource("/save-layout.png")));
                menuFile.add(menuItemSaveLayout);
                menuFile.addSeparator();

                //---- menuItemQuitTerminate ----
                menuItemQuitTerminate.setText(context.cfg.gs("Navigator.menu.QuitTerminate.text"));
                menuItemQuitTerminate.setMnemonic(context.cfg.gs("Navigator.menuItemQuitTerminate.mnemonic").charAt(0));
                menuItemQuitTerminate.setDisplayedMnemonicIndex(12);
                menuItemQuitTerminate.setIcon(new ImageIcon(getClass().getResource("/quit-and-stop.png")));
                menuFile.add(menuItemQuitTerminate);

                //---- menuItemFileQuit ----
                menuItemFileQuit.setText(context.cfg.gs("Navigator.menu.Quit.text"));
                menuItemFileQuit.setMnemonic(context.cfg.gs("Navigator.menu.Quit.mnemonic").charAt(0));
                menuItemFileQuit.setIcon(new ImageIcon(getClass().getResource("/quit.png")));
                menuFile.add(menuItemFileQuit);
            }
            menuBarMain.add(menuFile);

            //======== menuEdit ========
            {
                menuEdit.setText(context.cfg.gs("Navigator.menu.Edit.text"));
                menuEdit.setMnemonic(context.cfg.gs("Navigator.menu.Edit.mnemonic").charAt(0));

                //---- menuItemCopy ----
                menuItemCopy.setText(context.cfg.gs("Navigator.menu.Copy.text"));
                menuItemCopy.setMnemonic(context.cfg.gs("Navigator.menu.Copy.mnemonic").charAt(0));
                menuItemCopy.setIcon(new ImageIcon(getClass().getResource("/copy.png")));
                menuItemCopy.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_C, KeyEvent.CTRL_DOWN_MASK));
                menuEdit.add(menuItemCopy);

                //---- menuItemCut ----
                menuItemCut.setText(context.cfg.gs("Navigator.menu.Cut.text"));
                menuItemCut.setMnemonic(context.cfg.gs("Navigator.menu.Cut.mnemonic").charAt(0));
                menuItemCut.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_X, KeyEvent.CTRL_DOWN_MASK));
                menuItemCut.setIcon(new ImageIcon(getClass().getResource("/cut.png")));
                menuEdit.add(menuItemCut);

                //---- menuItemPaste ----
                menuItemPaste.setText(context.cfg.gs("Navigator.menu.Paste.text"));
                menuItemPaste.setMnemonic(context.cfg.gs("Navigator.menu.Paste.mnemonic").charAt(0));
                menuItemPaste.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_V, KeyEvent.CTRL_DOWN_MASK));
                menuItemPaste.setIcon(new ImageIcon(getClass().getResource("/paste.png")));
                menuEdit.add(menuItemPaste);
                menuEdit.addSeparator();

                //---- menuItemDelete ----
                menuItemDelete.setText(context.cfg.gs("Navigator.menu.Delete.text"));
                menuItemDelete.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0));
                menuItemDelete.setMnemonic(context.cfg.gs("Navigator.menu.Delete.mnemonic").charAt(0));
                menuItemDelete.setIcon(new ImageIcon(getClass().getResource("/delete-x.png")));
                menuEdit.add(menuItemDelete);
                menuEdit.addSeparator();

                //---- menuItemNewFolder ----
                menuItemNewFolder.setText(context.cfg.gs("Navigator.menu.New.folder.text"));
                menuItemNewFolder.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F7, 0));
                menuItemNewFolder.setMnemonic(context.cfg.gs("Navigator.menu.New.folder.mnemonic").charAt(0));
                menuItemNewFolder.setIcon(new ImageIcon(getClass().getResource("/new-folder.png")));
                menuEdit.add(menuItemNewFolder);

                //---- menuItemRename ----
                menuItemRename.setText(context.cfg.gs("Navigator.menu.Rename.text"));
                menuItemRename.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0));
                menuItemRename.setMnemonic(context.cfg.gs("Navigator.menu.Rename.mnemonic").charAt(0));
                menuItemRename.setIcon(new ImageIcon(getClass().getResource("/rename.png")));
                menuEdit.add(menuItemRename);

                //---- menuItemTouch ----
                menuItemTouch.setText(context.cfg.gs("Navigator.menu.Touch.text"));
                menuItemTouch.setMnemonic(context.cfg.gs("Navigator.menu.Touch.mnemonic").charAt(0));
                menuItemTouch.setIcon(new ImageIcon(getClass().getResource("/touch.png")));
                menuItemTouch.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_T, KeyEvent.CTRL_DOWN_MASK));
                menuEdit.add(menuItemTouch);
                menuEdit.addSeparator();

                //---- menuItemFind ----
                menuItemFind.setText(context.cfg.gs("Navigator.menu.Find.text"));
                menuItemFind.setMnemonic(context.cfg.gs("Navigator.menu.Find.mnemonic").charAt(0));
                menuItemFind.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F, KeyEvent.CTRL_DOWN_MASK));
                menuItemFind.setIcon(new ImageIcon(getClass().getResource("/find.png")));
                menuEdit.add(menuItemFind);

                //---- menuItemFindNext ----
                menuItemFindNext.setText(context.cfg.gs("Navigator.menuItemFindNext.text"));
                menuItemFindNext.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F3, 0));
                menuItemFindNext.setMnemonic(context.cfg.gs("Navigator.menuItemFindNext.mnemonic").charAt(0));
                menuItemFindNext.setIcon(new ImageIcon(getClass().getResource("/find-next.png")));
                menuEdit.add(menuItemFindNext);
            }
            menuBarMain.add(menuEdit);

            //======== menuView ========
            {
                menuView.setText(context.cfg.gs("Navigator.menu.View.text"));
                menuView.setMnemonic(context.cfg.gs("Navigator.menu.View.mnemonic").charAt(0));

                //---- menuItemProgress ----
                menuItemProgress.setText(context.cfg.gs("Navigator.menu.Progress.text"));
                menuItemProgress.setMnemonic(context.cfg.gs("Navigator.menu.Progress.mnemonic").charAt(0));
                menuItemProgress.setIcon(new ImageIcon(getClass().getResource("/progress.png")));
                menuView.add(menuItemProgress);

                //---- menuItemRefresh ----
                menuItemRefresh.setText(context.cfg.gs("Navigator.menu.Refresh.text"));
                menuItemRefresh.setMnemonic(context.cfg.gs("Navigator.menuItemRefresh.mnemonic").charAt(0));
                menuItemRefresh.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0));
                menuItemRefresh.setIcon(new ImageIcon(getClass().getResource("/refresh.png")));
                menuView.add(menuItemRefresh);
                menuView.addSeparator();

                //---- radioButtonAutoRefresh ----
                radioButtonAutoRefresh.setText(context.cfg.gs("Navigator.radioButtonAutoRefresh.text"));
                radioButtonAutoRefresh.setMnemonic(context.cfg.gs("Navigator.radioButtonAutoRefresh.mnemonic").charAt(0));
                menuView.add(radioButtonAutoRefresh);

                //---- menuItemShowHidden ----
                menuItemShowHidden.setText(context.cfg.gs("Navigator.menu.ShowHidden.text"));
                menuItemShowHidden.setMnemonic(context.cfg.gs("Navigator.menu.ShowHidden.mnemonic").charAt(0));
                menuItemShowHidden.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_H, KeyEvent.CTRL_DOWN_MASK));
                menuItemShowHidden.setDisplayedMnemonicIndex(5);
                menuItemShowHidden.setIcon(null);
                menuView.add(menuItemShowHidden);

                //---- menuItemShowNavigation ----
                menuItemShowNavigation.setText(context.cfg.gs("Navigator.menuItemShowNavigation.text"));
                menuItemShowNavigation.setMnemonic(context.cfg.gs("Navigator.menuItemShowNavigation.mnemonic").charAt(0));
                menuView.add(menuItemShowNavigation);

                //---- menuItemShowToolbar ----
                menuItemShowToolbar.setText(context.cfg.gs("Navigator.menuItemShowToolbar.text"));
                menuItemShowToolbar.setMnemonic(context.cfg.gs("Navigator.menuItemShowToolbar.mnemonic").charAt(0));
                menuView.add(menuItemShowToolbar);

                //---- menuItemWordWrap ----
                menuItemWordWrap.setText(context.cfg.gs("Navigator.menuItemWordWrap.text"));
                menuItemWordWrap.setMnemonic(context.cfg.gs("Navigator.menuItemWordWrap.mnemonic").charAt(0));
                menuItemWordWrap.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_R, KeyEvent.CTRL_DOWN_MASK));
                menuView.add(menuItemWordWrap);
            }
            menuBarMain.add(menuView);

            //======== menuBookmarks ========
            {
                menuBookmarks.setText(context.cfg.gs("Navigator.menu.Bookmarks.text"));
                menuBookmarks.setMnemonic(context.cfg.gs("Navigator.menu.Bookmarks.mnemonic").charAt(0));

                //---- menuItemAddBookmark ----
                menuItemAddBookmark.setText(context.cfg.gs("Navigator.menu.AddBookmark.text"));
                menuItemAddBookmark.setMnemonic(context.cfg.gs("Navigator.menuItemAddBookmark.mnemonic").charAt(0));
                menuItemAddBookmark.setIcon(new ImageIcon(getClass().getResource("/bookmark.png")));
                menuItemAddBookmark.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_B, KeyEvent.CTRL_DOWN_MASK));
                menuBookmarks.add(menuItemAddBookmark);

                //---- menuItemBookmarksDelete ----
                menuItemBookmarksDelete.setText(context.cfg.gs("Navigator.menu.BookmarksManage.text"));
                menuItemBookmarksDelete.setMnemonic(context.cfg.gs("Navigator.menuItemBookmarksDelete.mnemonic").charAt(0));
                menuItemBookmarksDelete.setIcon(new ImageIcon(getClass().getResource("/bookmark-delete.png")));
                menuBookmarks.add(menuItemBookmarksDelete);
                menuBookmarks.addSeparator();
            }
            menuBarMain.add(menuBookmarks);

            //======== menuTools ========
            {
                menuTools.setText(context.cfg.gs("Navigator.menu.Tools.text"));
                menuTools.setMnemonic(context.cfg.gs("Navigator.menu.Tools.mnemonic").charAt(0));

                //---- menuItemDuplicates ----
                menuItemDuplicates.setText(context.cfg.gs("Navigator.menu.Duplicates.text"));
                menuItemDuplicates.setMnemonic(context.cfg.gs("Navigator.menu.Duplicates.mnemonic").charAt(0));
                menuItemDuplicates.setIcon(new ImageIcon(getClass().getResource("/duplicates.png")));
                menuTools.add(menuItemDuplicates);

                //---- menuItemEmptyFinder ----
                menuItemEmptyFinder.setText(context.cfg.gs("Navigator.menuItemEmptyFinder.text"));
                menuItemEmptyFinder.setMnemonic(context.cfg.gs("Navigator.menuItemEmptyFinder.mnemonic").charAt(0));
                menuItemEmptyFinder.setIcon(new ImageIcon(getClass().getResource("/empties.png")));
                menuTools.add(menuItemEmptyFinder);
                menuTools.addSeparator();

                //---- menuItemArchiver ----
                menuItemArchiver.setText(context.cfg.gs("Navigator.menuItemArchiver.text"));
                menuItemArchiver.setMnemonic(context.cfg.gs("Navigator.menuItemArchiver.mnemonic").charAt(0));
                menuItemArchiver.setIcon(new ImageIcon(getClass().getResource("/archiver.png")));
                menuTools.add(menuItemArchiver);

                //---- menuItemCleanup ----
                menuItemCleanup.setText(context.cfg.gs("Navigator.menuItemCleanup.text"));
                menuItemCleanup.setMnemonic(context.cfg.gs("Navigator.menuItemCleanup.mnemonic").charAt(0));
                menuItemCleanup.setIcon(new ImageIcon(getClass().getResource("/cleanup.png")));
                menuTools.add(menuItemCleanup);

                //---- menuItemJunk ----
                menuItemJunk.setText(context.cfg.gs("Navigator.menu.Junk.text"));
                menuItemJunk.setMnemonic(context.cfg.gs("Navigator.menu.Junk.mnemonic").charAt(0));
                menuItemJunk.setIcon(new ImageIcon(getClass().getResource("/junk.png")));
                menuTools.add(menuItemJunk);

                //---- menuItemOperations ----
                menuItemOperations.setText(context.cfg.gs("Navigator.menuItemOperations.text"));
                menuItemOperations.setMnemonic(context.cfg.gs("Navigator.menuItemOperations.mnemonic").charAt(0));
                menuItemOperations.setIcon(new ImageIcon(getClass().getResource("/operations.png")));
                menuTools.add(menuItemOperations);

                //---- menuItemRenamer ----
                menuItemRenamer.setText(context.cfg.gs("Navigator.menu.Renamer.text"));
                menuItemRenamer.setMnemonic(context.cfg.gs("Navigator.menu.Renamer.mnemonic").charAt(0));
                menuItemRenamer.setIcon(new ImageIcon(getClass().getResource("/renamer.png")));
                menuTools.add(menuItemRenamer);

                //---- menuItemSleep ----
                menuItemSleep.setText(context.cfg.gs("Navigator.menuItemSleep.text"));
                menuItemSleep.setMnemonic(context.cfg.gs("Navigator.menuItemSleep.mnemonic").charAt(0));
                menuItemSleep.setIcon(new ImageIcon(getClass().getResource("/sleep.png")));
                menuTools.add(menuItemSleep);

                //---- menuItemExternalTools ----
                menuItemExternalTools.setText(context.cfg.gs("Navigator.menu.ExternalTools.text"));
                menuItemExternalTools.setMnemonic(context.cfg.gs("Navigator.menuItemExternalTools.mnemonic").charAt(0));
                menuItemExternalTools.setEnabled(false);
                menuItemExternalTools.setDisplayedMnemonicIndex(Integer.parseInt(context.cfg.gs("Navigator.menuItemExternalTools.displayedMnemonicIndex")));
                menuItemExternalTools.setToolTipText(context.cfg.gs("Z.not.implemented.yet"));
                menuItemExternalTools.setIcon(new ImageIcon(getClass().getResource("/external-manage.png")));
                menuItemExternalTools.setVisible(false);
                menuTools.add(menuItemExternalTools);

                //---- menuItemPlexGenerator ----
                menuItemPlexGenerator.setText(context.cfg.gs("Navigator.menu.PlexGenerator.text"));
                menuItemPlexGenerator.setEnabled(false);
                menuItemPlexGenerator.setMargin(new Insets(2, 18, 2, 2));
                menuItemPlexGenerator.setToolTipText(context.cfg.gs("Z.not.implemented.yet"));
                menuItemPlexGenerator.setVisible(false);
                menuTools.add(menuItemPlexGenerator);
            }
            menuBarMain.add(menuTools);

            //======== menuJobs ========
            {
                menuJobs.setText(context.cfg.gs("Navigator.menu.Jobs.text"));
                menuJobs.setMnemonic(context.cfg.gs("Navigator.menu.Jobs.mnemonic").charAt(0));
                menuJobs.setIcon(null);

                //---- menuItemJobsManage ----
                menuItemJobsManage.setText(context.cfg.gs("Navigator.menu.JobsManage.text"));
                menuItemJobsManage.setMnemonic(context.cfg.gs("Navigator.menu.JobsManage.mnemonic").charAt(0));
                menuItemJobsManage.setIcon(new ImageIcon(getClass().getResource("/jobs-manage.png")));
                menuJobs.add(menuItemJobsManage);
                menuJobs.addSeparator();
            }
            menuBarMain.add(menuJobs);

            //======== menuSystem ========
            {
                menuSystem.setText("System");
                menuSystem.setMnemonic(context.cfg.gs("Navigator.menuSystem.mnemonic").charAt(0));

                //---- menuItemHints ----
                menuItemHints.setText(context.cfg.gs("Navigator.menuItemHints.text"));
                menuItemHints.setMnemonic(context.cfg.gs("Navigator.menuItemHints.mnemonic").charAt(0));
                menuItemHints.setIcon(new ImageIcon(getClass().getResource("/hints.png")));
                menuItemHints.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F4, 0));
                menuSystem.add(menuItemHints);
                menuSystem.addSeparator();

                //---- menuItemBlacklist ----
                menuItemBlacklist.setText(context.cfg.gs("Navigator.menuItemBlacklist.text"));
                menuItemBlacklist.setMnemonic(context.cfg.gs("Navigator.menuItemBlacklist.mnemonic").charAt(0));
                menuItemBlacklist.setIcon(new ImageIcon(getClass().getResource("/blacklist.png")));
                menuSystem.add(menuItemBlacklist);

                //---- menuItemWhitelist ----
                menuItemWhitelist.setText(context.cfg.gs("Navigator.menuItemWhitelist.text"));
                menuItemWhitelist.setMnemonic(context.cfg.gs("Navigator.menuItemWhitelist.mnemonic").charAt(0));
                menuItemWhitelist.setIcon(new ImageIcon(getClass().getResource("/whitelist.png")));
                menuSystem.add(menuItemWhitelist);
                menuSystem.addSeparator();

                //---- menuItemAuthKeys ----
                menuItemAuthKeys.setText(context.cfg.gs("Navigator.menuItemAuthKeys.text"));
                menuItemAuthKeys.setMnemonic(context.cfg.gs("Navigator.menuItemAuthKeys.mnemonic").charAt(0));
                menuItemAuthKeys.setIcon(new ImageIcon(getClass().getResource("/auth-keys.png")));
                menuSystem.add(menuItemAuthKeys);

                //---- menuItemHintKeys ----
                menuItemHintKeys.setText(context.cfg.gs("Navigator.menuItemHintKeys.text"));
                menuItemHintKeys.setMnemonic(context.cfg.gs("Navigator.menuItemHintKeys.mnemonic_2").charAt(0));
                menuItemHintKeys.setIcon(new ImageIcon(getClass().getResource("/hint-keys.png")));
                menuSystem.add(menuItemHintKeys);
                menuSystem.addSeparator();

                //---- menuItemEmail ----
                menuItemEmail.setText(context.cfg.gs("Navigator.menu.Email.text"));
                menuItemEmail.setMnemonic(context.cfg.gs("Navigator.menuItemEmail.mnemonic").charAt(0));
                menuItemEmail.setIcon(new ImageIcon(getClass().getResource("/email.png")));
                menuSystem.add(menuItemEmail);

                //---- menuItemTemplates ----
                menuItemTemplates.setText(context.cfg.gs("Navigator.menuItemTemplates.text"));
                menuItemTemplates.setIcon(new ImageIcon(getClass().getResource("/template.png")));
                menuSystem.add(menuItemTemplates);
                menuSystem.addSeparator();

                //---- menuItemSettings ----
                menuItemSettings.setText(context.cfg.gs("Navigator.menu.Preferences.text"));
                menuItemSettings.setMnemonic(context.cfg.gs("Navigator.menuItemPreferences.mnemonic").charAt(0));
                menuItemSettings.setIcon(new ImageIcon(getClass().getResource("/settings.png")));
                menuSystem.add(menuItemSettings);
            }
            menuBarMain.add(menuSystem);

            //======== menuWindows ========
            {
                menuWindows.setText(context.cfg.gs("Navigator.menu.Windows.text"));
                menuWindows.setMnemonic(context.cfg.gs("Navigator.menu.Windows.mnemonic").charAt(0));

                //---- menuItemMaximize ----
                menuItemMaximize.setText(context.cfg.gs("Navigator.menu.Maximize.text"));
                menuItemMaximize.setMnemonic(context.cfg.gs("Navigator.menu.Maximize.mnemonic").charAt(0));
                menuItemMaximize.setIcon(new ImageIcon(getClass().getResource("/maximize.png")));
                menuWindows.add(menuItemMaximize);

                //---- menuItemMinimize ----
                menuItemMinimize.setText(context.cfg.gs("Navigator.menu.Minimize.text"));
                menuItemMinimize.setMnemonic(context.cfg.gs("Navigator.menu.Minimize.mnemonic").charAt(0));
                menuItemMinimize.setIcon(new ImageIcon(getClass().getResource("/minimize.png")));
                menuWindows.add(menuItemMinimize);

                //---- menuItemRestore ----
                menuItemRestore.setText(context.cfg.gs("Navigator.menu.Restore.text"));
                menuItemRestore.setMnemonic(context.cfg.gs("Navigator.menu.Restore.mnemonic").charAt(0));
                menuItemRestore.setIcon(new ImageIcon(getClass().getResource("/restore.png")));
                menuWindows.add(menuItemRestore);
                menuWindows.addSeparator();

                //---- menuItemResetDialogs ----
                menuItemResetDialogs.setText(context.cfg.gs("Navigator.menuItemResetDialogs.text"));
                menuItemResetDialogs.setToolTipText(context.cfg.gs("Navigator.menuItemResetDialogs.toolTipText"));
                menuItemResetDialogs.setIcon(new ImageIcon(getClass().getResource("/center.png")));
                menuWindows.add(menuItemResetDialogs);
                menuWindows.addSeparator();

                //---- menuItemSplitHorizontal ----
                menuItemSplitHorizontal.setText(context.cfg.gs("Navigator.menu.SplitHorizontal.text"));
                menuItemSplitHorizontal.setMnemonic(context.cfg.gs("Navigator.menu.SplitHorizontal.mnemonic").charAt(0));
                menuItemSplitHorizontal.setIcon(new ImageIcon(getClass().getResource("/horizontal.png")));
                menuWindows.add(menuItemSplitHorizontal);

                //---- menuItemSplitVertical ----
                menuItemSplitVertical.setText(context.cfg.gs("Navigator.menu.SplitVertical.text"));
                menuItemSplitVertical.setMnemonic(context.cfg.gs("Navigator.menu.SplitVertical.mnemonic").charAt(0));
                menuItemSplitVertical.setIcon(new ImageIcon(getClass().getResource("/vertical.png")));
                menuWindows.add(menuItemSplitVertical);
            }
            menuBarMain.add(menuWindows);

            //======== menuHelp ========
            {
                menuHelp.setText(context.cfg.gs("Navigator.menu.Help.text"));
                menuHelp.setMnemonic(context.cfg.gs("Navigator.menu.Help.mnemonic").charAt(0));

                //---- menuItemControls ----
                menuItemControls.setText(context.cfg.gs("Navigator.menu.Controls.text"));
                menuItemControls.setMnemonic(context.cfg.gs("Navigator.menu.Controls.mnemonic").charAt(0));
                menuItemControls.setIcon(new ImageIcon(getClass().getResource("/controls.png")));
                menuHelp.add(menuItemControls);

                //---- menuItemGettingStarted ----
                menuItemGettingStarted.setText(context.cfg.gs("Navigator.menuItemGettingStarted.text"));
                menuItemGettingStarted.setIcon(new ImageIcon(getClass().getResource("/getting-started.png")));
                menuItemGettingStarted.setMnemonic(context.cfg.gs("Navigator.menuItemGettingStarted.mnemonic_2").charAt(0));
                menuHelp.add(menuItemGettingStarted);
                menuHelp.addSeparator();

                //---- menuItemWebSite ----
                menuItemWebSite.setText(context.cfg.gs("Navigator.menuItemWebSite.text"));
                menuItemWebSite.setIcon(new ImageIcon(getClass().getResource("/website.png")));
                menuItemWebSite.setMnemonic(context.cfg.gs("Navigator.menuItemWebSite.mnemonic").charAt(0));
                menuHelp.add(menuItemWebSite);

                //---- menuItemDiscussions ----
                menuItemDiscussions.setText(context.cfg.gs("Navigator.menuItemDiscussions.text"));
                menuItemDiscussions.setMnemonic(context.cfg.gs("Navigator.menuItemDiscussions.mnemonic").charAt(0));
                menuItemDiscussions.setIcon(new ImageIcon(getClass().getResource("/discuss.png")));
                menuHelp.add(menuItemDiscussions);

                //---- menuItemDocumentation ----
                menuItemDocumentation.setText(context.cfg.gs("Navigator.menu.Documentation.text"));
                menuItemDocumentation.setMnemonic(context.cfg.gs("Navigator.menu.Documentation.mnemonic").charAt(0));
                menuItemDocumentation.setIcon(new ImageIcon(getClass().getResource("/external-link.png")));
                menuHelp.add(menuItemDocumentation);

                //---- menuItemGitHubProject ----
                menuItemGitHubProject.setText(context.cfg.gs("Navigator.menu.GitHubProject.text"));
                menuItemGitHubProject.setMnemonic(context.cfg.gs("Navigator.menuItemGitHubProject.mnemonic").charAt(0));
                menuItemGitHubProject.setIcon(new ImageIcon(getClass().getResource("/github.png")));
                menuHelp.add(menuItemGitHubProject);

                //---- menuItemIssue ----
                menuItemIssue.setText(context.cfg.gs("Navigator.menuItemIssue.text"));
                menuItemIssue.setMnemonic(context.cfg.gs("Navigator.menuItemIssue.mnemonic").charAt(0));
                menuItemIssue.setIcon(new ImageIcon(getClass().getResource("/issue.png")));
                menuItemIssue.setDisplayedMnemonicIndex(Integer.parseInt(context.cfg.gs("Navigator.menuItemIssue.displayedMnemonicIndex")));
                menuHelp.add(menuItemIssue);
                menuHelp.addSeparator();

                //---- menuItemChangelist ----
                menuItemChangelist.setText(context.cfg.gs("Navigator.menuItemChangelist.text"));
                menuItemChangelist.setMnemonic(context.cfg.gs("Navigator.menuItemChangelist.mnemonic").charAt(0));
                menuItemChangelist.setIcon(new ImageIcon(getClass().getResource("/changes.png")));
                menuHelp.add(menuItemChangelist);

                //---- menuItemReleaseNotes ----
                menuItemReleaseNotes.setText(context.cfg.gs("Navigator.menuItemReleaseNotes.text"));
                menuItemReleaseNotes.setIcon(new ImageIcon(getClass().getResource("/release-notes.png")));
                menuItemReleaseNotes.setMnemonic(context.cfg.gs("Navigator.menuItemReleaseNotes.mnemonic").charAt(0));
                menuHelp.add(menuItemReleaseNotes);
                menuHelp.addSeparator();

                //---- menuItemUpdates ----
                menuItemUpdates.setText(context.cfg.gs("Navigator.menuItemUpdates.text"));
                menuItemUpdates.setMnemonic(context.cfg.gs("Navigator.menuItemUpdates.mnemonic").charAt(0));
                menuItemUpdates.setIcon(new ImageIcon(getClass().getResource("/updates.png")));
                menuHelp.add(menuItemUpdates);

                //---- menuItemAbout ----
                menuItemAbout.setText(context.cfg.gs("Navigator.menu.About.text"));
                menuItemAbout.setMnemonic(context.cfg.gs("Navigator.menu.About.mnemonic").charAt(0));
                menuItemAbout.setIcon(new ImageIcon(getClass().getResource("/about.png")));
                menuHelp.add(menuItemAbout);
            }
            menuBarMain.add(menuHelp);

            //======== panelAlertsMenu ========
            {
                panelAlertsMenu.setOpaque(false);
                panelAlertsMenu.setPreferredSize(new Dimension(58, 21));
                panelAlertsMenu.setMinimumSize(new Dimension(58, 21));
                panelAlertsMenu.setMaximumSize(new Dimension(32767, 21));
                panelAlertsMenu.setLayout(new FlowLayout(FlowLayout.RIGHT, 10, 0));

                //---- labelAlertBlankMenu ----
                labelAlertBlankMenu.setIcon(new ImageIcon(getClass().getResource("/blank.png")));
                labelAlertBlankMenu.setHorizontalAlignment(SwingConstants.CENTER);
                labelAlertBlankMenu.setPreferredSize(new Dimension(14, 21));
                labelAlertBlankMenu.setMinimumSize(new Dimension(14, 21));
                labelAlertBlankMenu.setMaximumSize(new Dimension(14, 21));
                labelAlertBlankMenu.setIconTextGap(0);
                labelAlertBlankMenu.setAlignmentY(0.0F);
                panelAlertsMenu.add(labelAlertBlankMenu);

                //---- labelAlertHintsMenu ----
                labelAlertHintsMenu.setIcon(new ImageIcon(getClass().getResource("/hints.png")));
                labelAlertHintsMenu.setHorizontalAlignment(SwingConstants.CENTER);
                labelAlertHintsMenu.setIconTextGap(0);
                labelAlertHintsMenu.setToolTipText(context.cfg.gs("Navigator.hints.available"));
                labelAlertHintsMenu.setAlignmentY(0.0F);
                labelAlertHintsMenu.setPreferredSize(new Dimension(14, 21));
                labelAlertHintsMenu.setMinimumSize(new Dimension(14, 21));
                labelAlertHintsMenu.setMaximumSize(new Dimension(14, 21));
                labelAlertHintsMenu.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                panelAlertsMenu.add(labelAlertHintsMenu);

                //---- labelAlertUpdateMenu ----
                labelAlertUpdateMenu.setIcon(new ImageIcon(getClass().getResource("/updates.png")));
                labelAlertUpdateMenu.setHorizontalAlignment(SwingConstants.CENTER);
                labelAlertUpdateMenu.setIconTextGap(0);
                labelAlertUpdateMenu.setAlignmentY(0.0F);
                labelAlertUpdateMenu.setToolTipText(context.cfg.gs("Navigator.update.available"));
                labelAlertUpdateMenu.setPreferredSize(new Dimension(14, 21));
                labelAlertUpdateMenu.setMinimumSize(new Dimension(14, 21));
                labelAlertUpdateMenu.setMaximumSize(new Dimension(14, 21));
                labelAlertUpdateMenu.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                panelAlertsMenu.add(labelAlertUpdateMenu);

                //---- buttonHintTrackingMenu ----
                buttonHintTrackingMenu.setText(context.cfg.gs("Navigator.buttonHintTrackingMenu.text"));
                buttonHintTrackingMenu.setMnemonic(context.cfg.gs("Navigator.buttonHintTrackingMenu.mnemonic").charAt(0));
                buttonHintTrackingMenu.setFocusable(false);
                buttonHintTrackingMenu.setPreferredSize(new Dimension(124, 19));
                buttonHintTrackingMenu.setMinimumSize(new Dimension(124, 19));
                buttonHintTrackingMenu.setMaximumSize(new Dimension(124, 19));
                buttonHintTrackingMenu.setIcon(new ImageIcon(getClass().getResource("/hint-green.png")));
                buttonHintTrackingMenu.setActionCommand("hints");
                buttonHintTrackingMenu.setToolTipText(context.cfg.gs("Navigator.buttonHint.disabled.tooltip"));
                buttonHintTrackingMenu.setFont(buttonHintTrackingMenu.getFont().deriveFont(buttonHintTrackingMenu.getFont().getSize() - 2f));
                panelAlertsMenu.add(buttonHintTrackingMenu);

                //---- labelUserMenu ----
                labelUserMenu.setToolTipText(context.cfg.gs("Navigator.labelUserToolbar.toolTipText"));
                labelUserMenu.setVerticalTextPosition(SwingConstants.BOTTOM);
                labelUserMenu.setVerticalAlignment(SwingConstants.BOTTOM);
                panelAlertsMenu.add(labelUserMenu);
            }
            menuBarMain.add(panelAlertsMenu);
        }
        setJMenuBar(menuBarMain);

        //======== panelMain ========
        {
            panelMain.setPreferredSize(new Dimension(1162, 26));
            panelMain.setMaximumSize(new Dimension(2147483647, 26));
            panelMain.setMinimumSize(new Dimension(256, 26));
            panelMain.setLayout(new BoxLayout(panelMain, BoxLayout.PAGE_AXIS));

            //======== panelToolbar ========
            {
                panelToolbar.setMaximumSize(new Dimension(2147483647, 24));
                panelToolbar.setLayout(new BorderLayout());

                //======== menuToolbar ========
                {
                    menuToolbar.setComponentOrientation(ComponentOrientation.LEFT_TO_RIGHT);
                    menuToolbar.setFont(menuToolbar.getFont().deriveFont(menuToolbar.getFont().getSize() - 2f));
                    menuToolbar.setBorderPainted(false);
                    menuToolbar.setAlignmentX(1.0F);
                    menuToolbar.setMargin(new Insets(1, 0, 0, 0));

                    //---- menuTbCopy ----
                    menuTbCopy.setText(context.cfg.gs("Navigator.menuTbCopy.text"));
                    menuTbCopy.setIcon(new ImageIcon(getClass().getResource("/copy.png")));
                    menuTbCopy.setHorizontalAlignment(SwingConstants.CENTER);
                    menuTbCopy.setToolTipText(context.cfg.gs("Navigator.menuTbCopy.toolTipText"));
                    menuTbCopy.setFont(menuTbCopy.getFont().deriveFont(menuTbCopy.getFont().getSize() - 2f));
                    menuTbCopy.setAlignmentX(0.0F);
                    menuToolbar.add(menuTbCopy);

                    //---- menuTbCut ----
                    menuTbCut.setText(context.cfg.gs("Navigator.menuTbCut.text"));
                    menuTbCut.setIcon(new ImageIcon(getClass().getResource("/cut.png")));
                    menuTbCut.setHorizontalAlignment(SwingConstants.CENTER);
                    menuTbCut.setToolTipText(context.cfg.gs("Navigator.menuTbCut.toolTipText"));
                    menuTbCut.setFont(menuTbCut.getFont().deriveFont(menuTbCut.getFont().getSize() - 2f));
                    menuTbCut.setAlignmentX(0.0F);
                    menuToolbar.add(menuTbCut);

                    //---- menuTbPaste ----
                    menuTbPaste.setText(context.cfg.gs("Navigator.menuTbPaste.text"));
                    menuTbPaste.setIcon(new ImageIcon(getClass().getResource("/paste.png")));
                    menuTbPaste.setHorizontalAlignment(SwingConstants.CENTER);
                    menuTbPaste.setToolTipText(context.cfg.gs("Navigator.menuTbPaste.toolTipText"));
                    menuTbPaste.setFont(menuTbPaste.getFont().deriveFont(menuTbPaste.getFont().getSize() - 2f));
                    menuTbPaste.setAlignmentX(0.0F);
                    menuToolbar.add(menuTbPaste);

                    //---- menuTbDelete ----
                    menuTbDelete.setText(context.cfg.gs("Navigator.menuTbDelete.text"));
                    menuTbDelete.setIcon(new ImageIcon(getClass().getResource("/delete-x.png")));
                    menuTbDelete.setHorizontalAlignment(SwingConstants.CENTER);
                    menuTbDelete.setToolTipText(context.cfg.gs("Navigator.menuTbDelete.toolTipText"));
                    menuTbDelete.setFont(menuTbDelete.getFont().deriveFont(menuTbDelete.getFont().getSize() - 2f));
                    menuTbDelete.setAlignmentX(0.0F);
                    menuToolbar.add(menuTbDelete);

                    //---- menuTbNewFolder ----
                    menuTbNewFolder.setText(context.cfg.gs("Navigator.menuTbNewFolder.text"));
                    menuTbNewFolder.setIcon(new ImageIcon(getClass().getResource("/new-folder.png")));
                    menuTbNewFolder.setHorizontalAlignment(SwingConstants.CENTER);
                    menuTbNewFolder.setToolTipText(context.cfg.gs("Navigator.menuTbNewFolder.toolTipText"));
                    menuTbNewFolder.setFont(menuTbNewFolder.getFont().deriveFont(menuTbNewFolder.getFont().getSize() - 2f));
                    menuTbNewFolder.setAlignmentX(0.0F);
                    menuToolbar.add(menuTbNewFolder);

                    //---- menuTbRefresh ----
                    menuTbRefresh.setText(context.cfg.gs("Navigator.menuTbRefresh.text"));
                    menuTbRefresh.setIcon(new ImageIcon(getClass().getResource("/refresh.png")));
                    menuTbRefresh.setHorizontalAlignment(SwingConstants.CENTER);
                    menuTbRefresh.setToolTipText(context.cfg.gs("Navigator.menuTbRefresh.toolTipText"));
                    menuTbRefresh.setFont(menuTbRefresh.getFont().deriveFont(menuTbRefresh.getFont().getSize() - 2f));
                    menuTbRefresh.setAlignmentX(0.0F);
                    menuToolbar.add(menuTbRefresh);
                }
                panelToolbar.add(menuToolbar, BorderLayout.WEST);

                //======== panelAlertsToolbar ========
                {
                    panelAlertsToolbar.setAlignmentX(-1.0F);
                    panelAlertsToolbar.setMaximumSize(new Dimension(32767, 26));
                    panelAlertsToolbar.setOpaque(false);
                    panelAlertsToolbar.setLayout(new FlowLayout(FlowLayout.RIGHT, 10, 0));

                    //---- labelAlertBlankToolbar ----
                    labelAlertBlankToolbar.setIcon(new ImageIcon(getClass().getResource("/blank.png")));
                    labelAlertBlankToolbar.setHorizontalAlignment(SwingConstants.CENTER);
                    labelAlertBlankToolbar.setPreferredSize(new Dimension(14, 26));
                    labelAlertBlankToolbar.setMinimumSize(new Dimension(14, 26));
                    labelAlertBlankToolbar.setMaximumSize(new Dimension(14, 26));
                    labelAlertBlankToolbar.setIconTextGap(0);
                    labelAlertBlankToolbar.setAlignmentY(0.0F);
                    panelAlertsToolbar.add(labelAlertBlankToolbar);

                    //---- labelAlertHintsToolbar ----
                    labelAlertHintsToolbar.setIcon(new ImageIcon(getClass().getResource("/hints.png")));
                    labelAlertHintsToolbar.setHorizontalAlignment(SwingConstants.CENTER);
                    labelAlertHintsToolbar.setIconTextGap(0);
                    labelAlertHintsToolbar.setToolTipText(context.cfg.gs("Navigator.hints.available"));
                    labelAlertHintsToolbar.setAlignmentY(0.0F);
                    labelAlertHintsToolbar.setPreferredSize(new Dimension(14, 26));
                    labelAlertHintsToolbar.setMinimumSize(new Dimension(14, 26));
                    labelAlertHintsToolbar.setMaximumSize(new Dimension(14, 26));
                    labelAlertHintsToolbar.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                    panelAlertsToolbar.add(labelAlertHintsToolbar);

                    //---- labelAlertUpdateToolbar ----
                    labelAlertUpdateToolbar.setIcon(new ImageIcon(getClass().getResource("/updates.png")));
                    labelAlertUpdateToolbar.setHorizontalAlignment(SwingConstants.CENTER);
                    labelAlertUpdateToolbar.setIconTextGap(0);
                    labelAlertUpdateToolbar.setAlignmentY(0.0F);
                    labelAlertUpdateToolbar.setToolTipText(context.cfg.gs("Navigator.update.available"));
                    labelAlertUpdateToolbar.setPreferredSize(new Dimension(14, 26));
                    labelAlertUpdateToolbar.setMinimumSize(new Dimension(14, 26));
                    labelAlertUpdateToolbar.setMaximumSize(new Dimension(14, 26));
                    labelAlertUpdateToolbar.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                    panelAlertsToolbar.add(labelAlertUpdateToolbar);

                    //---- buttonHintTrackingToolbar ----
                    buttonHintTrackingToolbar.setText(context.cfg.gs("Navigator.buttonHintTrackingToolbar.text"));
                    buttonHintTrackingToolbar.setMnemonic(context.cfg.gs("Navigator.buttonHintTrackingToolbar.mnemonic").charAt(0));
                    buttonHintTrackingToolbar.setFocusable(false);
                    buttonHintTrackingToolbar.setPreferredSize(new Dimension(124, 24));
                    buttonHintTrackingToolbar.setMinimumSize(new Dimension(124, 24));
                    buttonHintTrackingToolbar.setMaximumSize(new Dimension(124, 24));
                    buttonHintTrackingToolbar.setIcon(new ImageIcon(getClass().getResource("/hint-green.png")));
                    buttonHintTrackingToolbar.setActionCommand("hints");
                    buttonHintTrackingToolbar.setToolTipText(context.cfg.gs("Navigator.buttonHint.disabled.tooltip"));
                    buttonHintTrackingToolbar.setFont(buttonHintTrackingToolbar.getFont().deriveFont(buttonHintTrackingToolbar.getFont().getSize() - 2f));
                    panelAlertsToolbar.add(buttonHintTrackingToolbar);

                    //---- labelUserToolbar ----
                    labelUserToolbar.setToolTipText(context.cfg.gs("Navigator.labelUserToolbar.toolTipText"));
                    panelAlertsToolbar.add(labelUserToolbar);
                }
                panelToolbar.add(panelAlertsToolbar, BorderLayout.EAST);
            }
            panelMain.add(panelToolbar);

            //---- vSpacer5 ----
            vSpacer5.setPreferredSize(new Dimension(2, 3));
            vSpacer5.setMinimumSize(new Dimension(2, 3));
            vSpacer5.setMaximumSize(new Dimension(2, 3));
            panelMain.add(vSpacer5);

            //======== tabbedPaneMain ========
            {
                tabbedPaneMain.setFocusable(false);
                tabbedPaneMain.setName("main");
                tabbedPaneMain.addChangeListener(e -> tabbedPaneMainStateChanged(e));

                //======== splitPaneBrowser ========
                {
                    splitPaneBrowser.setOrientation(JSplitPane.VERTICAL_SPLIT);
                    splitPaneBrowser.setLastDividerLocation(400);
                    splitPaneBrowser.setMinimumSize(new Dimension(0, 0));
                    splitPaneBrowser.setContinuousLayout(true);
                    splitPaneBrowser.setDividerLocation(400);

                    //======== panelBrowserTop ========
                    {
                        panelBrowserTop.setLayout(new BorderLayout());

                        //======== panelLocationAndButtons ========
                        {
                            panelLocationAndButtons.setFocusable(false);
                            panelLocationAndButtons.setMinimumSize(new Dimension(219, 36));
                            panelLocationAndButtons.setMaximumSize(new Dimension(32767, 36));
                            panelLocationAndButtons.setPreferredSize(new Dimension(1088, 36));
                            panelLocationAndButtons.setLayout(new BorderLayout());

                            //======== panelLocationAndTracker ========
                            {
                                panelLocationAndTracker.setPreferredSize(new Dimension(1088, 38));
                                panelLocationAndTracker.setMinimumSize(new Dimension(327, 38));
                                panelLocationAndTracker.setLayout(new BorderLayout());

                                //---- vSpacer1 ----
                                vSpacer1.setPreferredSize(new Dimension(10, 4));
                                vSpacer1.setMinimumSize(new Dimension(12, 4));
                                vSpacer1.setMaximumSize(new Dimension(32767, 4));
                                panelLocationAndTracker.add(vSpacer1, BorderLayout.NORTH);

                                //======== panelLocation ========
                                {
                                    panelLocation.setFocusable(false);
                                    panelLocation.setPreferredSize(new Dimension(952, 30));
                                    panelLocation.setMinimumSize(new Dimension(191, 30));
                                    panelLocation.setMaximumSize(new Dimension(32767, 30));
                                    panelLocation.setLayout(new BorderLayout());

                                    //======== panelLocationLeft ========
                                    {
                                        panelLocationLeft.setPreferredSize(new Dimension(142, 30));
                                        panelLocationLeft.setMinimumSize(new Dimension(142, 30));
                                        panelLocationLeft.setMaximumSize(new Dimension(2147483647, 30));
                                        panelLocationLeft.setLayout(new GridBagLayout());
                                        ((GridBagLayout)panelLocationLeft.getLayout()).columnWidths = new int[] {0, 0, 0, 0, 0};
                                        ((GridBagLayout)panelLocationLeft.getLayout()).columnWeights = new double[] {1.0, 1.0, 1.0, 0.0, 1.0E-4};
                                        ((GridBagLayout)panelLocationLeft.getLayout()).rowWeights = new double[] {1.0};

                                        //---- buttonBack ----
                                        buttonBack.setText("<html>&lt;</html>");
                                        buttonBack.setMaximumSize(new Dimension(24, 24));
                                        buttonBack.setMinimumSize(new Dimension(24, 24));
                                        buttonBack.setPreferredSize(new Dimension(24, 24));
                                        buttonBack.setToolTipText(context.cfg.gs("Navigator.buttonBack.toolTipText"));
                                        buttonBack.setActionCommand("navBack");
                                        buttonBack.setFocusable(false);
                                        buttonBack.setDefaultCapable(false);
                                        buttonBack.setHorizontalTextPosition(SwingConstants.CENTER);
                                        panelLocationLeft.add(buttonBack, new GridBagConstraints(0, 0, 1, 1, 0.0, 0.0,
                                            GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                            new Insets(0, 4, 0, 0), 0, 0));

                                        //---- buttonForward ----
                                        buttonForward.setText("<html>&gt;</html>");
                                        buttonForward.setMaximumSize(new Dimension(24, 24));
                                        buttonForward.setMinimumSize(new Dimension(24, 24));
                                        buttonForward.setPreferredSize(new Dimension(24, 24));
                                        buttonForward.setToolTipText(context.cfg.gs("Navigator.buttonForward.toolTipText"));
                                        buttonForward.setActionCommand("NavForward");
                                        buttonForward.setFocusable(false);
                                        buttonForward.setDefaultCapable(false);
                                        buttonForward.setHorizontalTextPosition(SwingConstants.CENTER);
                                        panelLocationLeft.add(buttonForward, new GridBagConstraints(1, 0, 1, 1, 0.0, 0.0,
                                            GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                            new Insets(0, 4, 0, 0), 0, 0));

                                        //---- buttonUp ----
                                        buttonUp.setText("^");
                                        buttonUp.setMaximumSize(new Dimension(24, 24));
                                        buttonUp.setMinimumSize(new Dimension(24, 24));
                                        buttonUp.setPreferredSize(new Dimension(24, 24));
                                        buttonUp.setToolTipText(context.cfg.gs("Navigator.buttonUp.toolTipText"));
                                        buttonUp.setActionCommand("NavUp");
                                        buttonUp.setFocusable(false);
                                        buttonUp.setDefaultCapable(false);
                                        buttonUp.setHorizontalTextPosition(SwingConstants.CENTER);
                                        panelLocationLeft.add(buttonUp, new GridBagConstraints(2, 0, 1, 1, 0.0, 0.0,
                                            GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                            new Insets(0, 4, 0, 4), 0, 0));
                                    }
                                    panelLocation.add(panelLocationLeft, BorderLayout.WEST);

                                    //---- textFieldLocation ----
                                    textFieldLocation.setPreferredSize(new Dimension(810, 30));
                                    textFieldLocation.setHorizontalAlignment(SwingConstants.LEFT);
                                    textFieldLocation.setToolTipText(context.cfg.gs("Navigator.textFieldLocation.toolTipText"));
                                    textFieldLocation.setName("location");
                                    textFieldLocation.setEditable(false);
                                    textFieldLocation.setMaximumSize(new Dimension(2147483647, 30));
                                    textFieldLocation.setMargin(new Insets(0, 6, 0, 6));
                                    textFieldLocation.setMinimumSize(new Dimension(49, 30));
                                    panelLocation.add(textFieldLocation, BorderLayout.CENTER);

                                    //---- hSpacer1 ----
                                    hSpacer1.setPreferredSize(new Dimension(4, 30));
                                    hSpacer1.setMinimumSize(new Dimension(4, 30));
                                    hSpacer1.setMaximumSize(new Dimension(4, 30));
                                    panelLocation.add(hSpacer1, BorderLayout.EAST);
                                }
                                panelLocationAndTracker.add(panelLocation, BorderLayout.CENTER);

                                //======== panelHintTracking ========
                                {
                                    panelHintTracking.setMaximumSize(new Dimension(136, 30));
                                    panelHintTracking.setMinimumSize(new Dimension(136, 30));
                                    panelHintTracking.setPreferredSize(new Dimension(136, 30));
                                    panelHintTracking.setLayout(new BorderLayout());

                                    //---- buttonHintTracking ----
                                    buttonHintTracking.setText(context.cfg.gs("Navigator.buttonHintTracking.text"));
                                    buttonHintTracking.setMnemonic(context.cfg.gs("Navigator.buttonHintTracking.mnemonic").charAt(0));
                                    buttonHintTracking.setFocusable(false);
                                    buttonHintTracking.setPreferredSize(new Dimension(124, 30));
                                    buttonHintTracking.setMinimumSize(new Dimension(124, 30));
                                    buttonHintTracking.setMaximumSize(new Dimension(124, 30));
                                    buttonHintTracking.setIcon(new ImageIcon(getClass().getResource("/hint-green.png")));
                                    buttonHintTracking.setActionCommand("hints");
                                    buttonHintTracking.setToolTipText(context.cfg.gs("Navigator.buttonHint.disabled.tooltip"));
                                    panelHintTracking.add(buttonHintTracking, BorderLayout.CENTER);

                                    //---- hSpacer2 ----
                                    hSpacer2.setPreferredSize(new Dimension(6, 30));
                                    hSpacer2.setMinimumSize(new Dimension(6, 30));
                                    hSpacer2.setMaximumSize(new Dimension(6, 30));
                                    panelHintTracking.add(hSpacer2, BorderLayout.EAST);
                                }
                                panelLocationAndTracker.add(panelHintTracking, BorderLayout.EAST);

                                //---- vSpacer2 ----
                                vSpacer2.setPreferredSize(new Dimension(10, 2));
                                vSpacer2.setMinimumSize(new Dimension(10, 2));
                                vSpacer2.setMaximumSize(new Dimension(10, 2));
                                panelLocationAndTracker.add(vSpacer2, BorderLayout.SOUTH);
                            }
                            panelLocationAndButtons.add(panelLocationAndTracker, BorderLayout.CENTER);
                        }
                        panelBrowserTop.add(panelLocationAndButtons, BorderLayout.NORTH);

                        //======== splitPaneTwoBrowsers ========
                        {
                            splitPaneTwoBrowsers.setDividerLocation(506);
                            splitPaneTwoBrowsers.setLastDividerLocation(516);
                            splitPaneTwoBrowsers.setPreferredSize(new Dimension(812, 390));
                            splitPaneTwoBrowsers.setResizeWeight(0.5);
                            splitPaneTwoBrowsers.setContinuousLayout(true);
                            splitPaneTwoBrowsers.setMinimumSize(new Dimension(0, 0));
                            splitPaneTwoBrowsers.setFocusable(false);

                            //======== tabbedPaneBrowserOne ========
                            {
                                tabbedPaneBrowserOne.setTabPlacement(SwingConstants.LEFT);
                                tabbedPaneBrowserOne.setFocusable(false);
                                tabbedPaneBrowserOne.setMinimumSize(new Dimension(0, 0));
                                tabbedPaneBrowserOne.setName("browserOne");

                                //======== panelCollectionOne ========
                                {
                                    panelCollectionOne.setFocusable(false);
                                    panelCollectionOne.setMinimumSize(new Dimension(0, 0));
                                    panelCollectionOne.setLayout(new BoxLayout(panelCollectionOne, BoxLayout.X_AXIS));

                                    //======== splitPaneCollectionOne ========
                                    {
                                        splitPaneCollectionOne.setDividerLocation(150);
                                        splitPaneCollectionOne.setFocusable(false);
                                        splitPaneCollectionOne.setBorder(null);
                                        splitPaneCollectionOne.setResizeWeight(0.5);
                                        splitPaneCollectionOne.setContinuousLayout(true);
                                        splitPaneCollectionOne.setMinimumSize(new Dimension(0, 0));

                                        //======== scrollPaneTreeCollectionOne ========
                                        {
                                            scrollPaneTreeCollectionOne.setFocusable(false);
                                            scrollPaneTreeCollectionOne.setPreferredSize(new Dimension(103, 384));
                                            scrollPaneTreeCollectionOne.setMinimumSize(new Dimension(0, 0));

                                            //---- treeCollectionOne ----
                                            treeCollectionOne.setAutoscrolls(true);
                                            treeCollectionOne.setDragEnabled(true);
                                            treeCollectionOne.setDropMode(DropMode.ON_OR_INSERT);
                                            treeCollectionOne.setComponentPopupMenu(popupMenuBrowser);
                                            treeCollectionOne.setMaximumSize(new Dimension(32767, 72));
                                            scrollPaneTreeCollectionOne.setViewportView(treeCollectionOne);
                                        }
                                        splitPaneCollectionOne.setLeftComponent(scrollPaneTreeCollectionOne);

                                        //======== scrollPaneTableCollectionOne ========
                                        {
                                            scrollPaneTableCollectionOne.setFocusable(false);
                                            scrollPaneTableCollectionOne.setPreferredSize(new Dimension(756, 384));
                                            scrollPaneTableCollectionOne.setMinimumSize(new Dimension(0, 0));

                                            //---- tableCollectionOne ----
                                            tableCollectionOne.setPreferredScrollableViewportSize(new Dimension(754, 400));
                                            tableCollectionOne.setFillsViewportHeight(true);
                                            tableCollectionOne.setDragEnabled(true);
                                            tableCollectionOne.setDropMode(DropMode.ON_OR_INSERT_ROWS);
                                            tableCollectionOne.setComponentPopupMenu(popupMenuBrowser);
                                            tableCollectionOne.setShowHorizontalLines(false);
                                            tableCollectionOne.setShowVerticalLines(false);
                                            tableCollectionOne.setAutoResizeMode(JTable.AUTO_RESIZE_NEXT_COLUMN);
                                            tableCollectionOne.setName("tableCollectionOne");
                                            tableCollectionOne.setAutoCreateRowSorter(true);
                                            scrollPaneTableCollectionOne.setViewportView(tableCollectionOne);
                                        }
                                        splitPaneCollectionOne.setRightComponent(scrollPaneTableCollectionOne);
                                    }
                                    panelCollectionOne.add(splitPaneCollectionOne);
                                }
                                tabbedPaneBrowserOne.addTab(context.cfg.gs("Navigator.panel.CollectionOne.tab.title"), panelCollectionOne);
                                tabbedPaneBrowserOne.setMnemonicAt(0, context.cfg.gs("Navigator.panel.CollectionOne.tab.mnemonic").charAt(0));

                                //======== panelSystemOne ========
                                {
                                    panelSystemOne.setFocusable(false);
                                    panelSystemOne.setMinimumSize(new Dimension(0, 0));
                                    panelSystemOne.setLayout(new BoxLayout(panelSystemOne, BoxLayout.X_AXIS));

                                    //======== splitPaneSystemOne ========
                                    {
                                        splitPaneSystemOne.setBorder(null);
                                        splitPaneSystemOne.setDividerLocation(150);
                                        splitPaneSystemOne.setResizeWeight(0.5);
                                        splitPaneSystemOne.setContinuousLayout(true);
                                        splitPaneSystemOne.setMinimumSize(new Dimension(0, 0));

                                        //======== scrollPaneTreeSystemOne ========
                                        {
                                            scrollPaneTreeSystemOne.setMinimumSize(new Dimension(0, 0));

                                            //---- treeSystemOne ----
                                            treeSystemOne.setAutoscrolls(true);
                                            treeSystemOne.setDragEnabled(true);
                                            treeSystemOne.setDropMode(DropMode.ON_OR_INSERT);
                                            treeSystemOne.setComponentPopupMenu(popupMenuBrowser);
                                            scrollPaneTreeSystemOne.setViewportView(treeSystemOne);
                                        }
                                        splitPaneSystemOne.setLeftComponent(scrollPaneTreeSystemOne);

                                        //======== scrollPaneTableSystemOne ========
                                        {
                                            scrollPaneTableSystemOne.setMinimumSize(new Dimension(0, 0));

                                            //---- tableSystemOne ----
                                            tableSystemOne.setPreferredScrollableViewportSize(new Dimension(754, 400));
                                            tableSystemOne.setFillsViewportHeight(true);
                                            tableSystemOne.setDragEnabled(true);
                                            tableSystemOne.setDropMode(DropMode.ON_OR_INSERT_ROWS);
                                            tableSystemOne.setComponentPopupMenu(popupMenuBrowser);
                                            tableSystemOne.setShowHorizontalLines(false);
                                            tableSystemOne.setShowVerticalLines(false);
                                            tableSystemOne.setAutoResizeMode(JTable.AUTO_RESIZE_NEXT_COLUMN);
                                            tableSystemOne.setName("tableSystemOne");
                                            tableSystemOne.setAutoCreateRowSorter(true);
                                            scrollPaneTableSystemOne.setViewportView(tableSystemOne);
                                        }
                                        splitPaneSystemOne.setRightComponent(scrollPaneTableSystemOne);
                                    }
                                    panelSystemOne.add(splitPaneSystemOne);
                                }
                                tabbedPaneBrowserOne.addTab(context.cfg.gs("Navigator.panel.SystemOne.tab.title"), panelSystemOne);
                                tabbedPaneBrowserOne.setMnemonicAt(1, context.cfg.gs("Navigator.panel.SystemOne.tab.mnemonic").charAt(0));
                            }
                            splitPaneTwoBrowsers.setLeftComponent(tabbedPaneBrowserOne);

                            //======== tabbedPaneBrowserTwo ========
                            {
                                tabbedPaneBrowserTwo.setTabPlacement(SwingConstants.LEFT);
                                tabbedPaneBrowserTwo.setPreferredSize(new Dimension(950, 427));
                                tabbedPaneBrowserTwo.setMinimumSize(new Dimension(0, 0));
                                tabbedPaneBrowserTwo.setAutoscrolls(true);
                                tabbedPaneBrowserTwo.setFocusable(false);
                                tabbedPaneBrowserTwo.setComponentPopupMenu(popupMenuBrowser);
                                tabbedPaneBrowserTwo.setName("browserTwo");

                                //======== panelCollectionTwo ========
                                {
                                    panelCollectionTwo.setMinimumSize(new Dimension(0, 0));
                                    panelCollectionTwo.setFocusable(false);
                                    panelCollectionTwo.setLayout(new BoxLayout(panelCollectionTwo, BoxLayout.X_AXIS));

                                    //======== splitPaneCollectionTwo ========
                                    {
                                        splitPaneCollectionTwo.setBorder(null);
                                        splitPaneCollectionTwo.setDividerLocation(150);
                                        splitPaneCollectionTwo.setResizeWeight(0.5);
                                        splitPaneCollectionTwo.setContinuousLayout(true);
                                        splitPaneCollectionTwo.setMinimumSize(new Dimension(0, 0));
                                        splitPaneCollectionTwo.setFocusable(false);

                                        //======== scrollPaneTreeCollectionTwo ========
                                        {
                                            scrollPaneTreeCollectionTwo.setPreferredSize(new Dimension(103, 384));
                                            scrollPaneTreeCollectionTwo.setMinimumSize(new Dimension(0, 0));

                                            //---- treeCollectionTwo ----
                                            treeCollectionTwo.setDragEnabled(true);
                                            treeCollectionTwo.setDropMode(DropMode.ON_OR_INSERT);
                                            treeCollectionTwo.setComponentPopupMenu(popupMenuBrowser);
                                            scrollPaneTreeCollectionTwo.setViewportView(treeCollectionTwo);
                                        }
                                        splitPaneCollectionTwo.setLeftComponent(scrollPaneTreeCollectionTwo);

                                        //======== scrollPaneTableCollectionTwo ========
                                        {
                                            scrollPaneTableCollectionTwo.setPreferredSize(new Dimension(756, 384));
                                            scrollPaneTableCollectionTwo.setMinimumSize(new Dimension(0, 0));

                                            //---- tableCollectionTwo ----
                                            tableCollectionTwo.setPreferredScrollableViewportSize(new Dimension(754, 400));
                                            tableCollectionTwo.setFillsViewportHeight(true);
                                            tableCollectionTwo.setDragEnabled(true);
                                            tableCollectionTwo.setDropMode(DropMode.ON_OR_INSERT_ROWS);
                                            tableCollectionTwo.setComponentPopupMenu(popupMenuBrowser);
                                            tableCollectionTwo.setShowHorizontalLines(false);
                                            tableCollectionTwo.setShowVerticalLines(false);
                                            tableCollectionTwo.setAutoResizeMode(JTable.AUTO_RESIZE_NEXT_COLUMN);
                                            tableCollectionTwo.setName("tableCollectionTwo");
                                            tableCollectionTwo.setAutoCreateRowSorter(true);
                                            scrollPaneTableCollectionTwo.setViewportView(tableCollectionTwo);
                                        }
                                        splitPaneCollectionTwo.setRightComponent(scrollPaneTableCollectionTwo);
                                    }
                                    panelCollectionTwo.add(splitPaneCollectionTwo);
                                }
                                tabbedPaneBrowserTwo.addTab(context.cfg.gs("Navigator.panel.CollectionTwo.tab.title"), panelCollectionTwo);
                                tabbedPaneBrowserTwo.setMnemonicAt(0, context.cfg.gs("Navigator.panel.CollectionTwo.tab.mnemonic").charAt(0));

                                //======== panelSystemTwo ========
                                {
                                    panelSystemTwo.setMinimumSize(new Dimension(0, 0));
                                    panelSystemTwo.setLayout(new BoxLayout(panelSystemTwo, BoxLayout.X_AXIS));

                                    //======== splitPaneSystemTwo ========
                                    {
                                        splitPaneSystemTwo.setBorder(null);
                                        splitPaneSystemTwo.setDividerLocation(150);
                                        splitPaneSystemTwo.setResizeWeight(0.5);
                                        splitPaneSystemTwo.setContinuousLayout(true);
                                        splitPaneSystemTwo.setMinimumSize(new Dimension(0, 0));

                                        //======== scrollPaneTreeSystemTwo ========
                                        {
                                            scrollPaneTreeSystemTwo.setMinimumSize(new Dimension(0, 0));

                                            //---- treeSystemTwo ----
                                            treeSystemTwo.setAutoscrolls(true);
                                            treeSystemTwo.setDragEnabled(true);
                                            treeSystemTwo.setDropMode(DropMode.ON_OR_INSERT);
                                            treeSystemTwo.setComponentPopupMenu(popupMenuBrowser);
                                            scrollPaneTreeSystemTwo.setViewportView(treeSystemTwo);
                                        }
                                        splitPaneSystemTwo.setLeftComponent(scrollPaneTreeSystemTwo);

                                        //======== scrollPaneTableSystemTwo ========
                                        {
                                            scrollPaneTableSystemTwo.setMinimumSize(new Dimension(0, 0));

                                            //---- tableSystemTwo ----
                                            tableSystemTwo.setPreferredScrollableViewportSize(new Dimension(754, 400));
                                            tableSystemTwo.setFillsViewportHeight(true);
                                            tableSystemTwo.setDragEnabled(true);
                                            tableSystemTwo.setDropMode(DropMode.ON_OR_INSERT_ROWS);
                                            tableSystemTwo.setComponentPopupMenu(popupMenuBrowser);
                                            tableSystemTwo.setShowHorizontalLines(false);
                                            tableSystemTwo.setShowVerticalLines(false);
                                            tableSystemTwo.setAutoResizeMode(JTable.AUTO_RESIZE_NEXT_COLUMN);
                                            tableSystemTwo.setName("tableSystemTwo");
                                            tableSystemTwo.setAutoCreateRowSorter(true);
                                            scrollPaneTableSystemTwo.setViewportView(tableSystemTwo);
                                        }
                                        splitPaneSystemTwo.setRightComponent(scrollPaneTableSystemTwo);
                                    }
                                    panelSystemTwo.add(splitPaneSystemTwo);
                                }
                                tabbedPaneBrowserTwo.addTab(context.cfg.gs("Navigator.panel.SystemTwo.tab.title"), panelSystemTwo);
                                tabbedPaneBrowserTwo.setMnemonicAt(1, context.cfg.gs("Navigator.panel.SystemTwo.tab.mnemonic").charAt(0));
                            }
                            splitPaneTwoBrowsers.setRightComponent(tabbedPaneBrowserTwo);
                        }
                        panelBrowserTop.add(splitPaneTwoBrowsers, BorderLayout.CENTER);
                    }
                    splitPaneBrowser.setTopComponent(panelBrowserTop);

                    //======== tabbedPaneNavigatorBottom ========
                    {
                        tabbedPaneNavigatorBottom.setTabPlacement(SwingConstants.BOTTOM);
                        tabbedPaneNavigatorBottom.setPreferredSize(new Dimension(1160, 90));
                        tabbedPaneNavigatorBottom.setFocusable(false);
                        tabbedPaneNavigatorBottom.setMinimumSize(new Dimension(0, 0));
                        tabbedPaneNavigatorBottom.setAutoscrolls(true);

                        //======== scrollPaneLog ========
                        {
                            scrollPaneLog.setFocusable(false);
                            scrollPaneLog.setMinimumSize(new Dimension(0, 0));
                            scrollPaneLog.setAutoscrolls(true);

                            //---- textAreaLog ----
                            textAreaLog.setEditable(false);
                            textAreaLog.setTabSize(4);
                            textAreaLog.setLineWrap(true);
                            textAreaLog.setMinimumSize(new Dimension(0, 0));
                            textAreaLog.setComponentPopupMenu(popupMenuLog);
                            textAreaLog.setVerifyInputWhenFocusTarget(false);
                            textAreaLog.setFont(new Font("Courier 10 Pitch", Font.PLAIN, 12));
                            textAreaLog.setWrapStyleWord(true);
                            scrollPaneLog.setViewportView(textAreaLog);
                        }
                        tabbedPaneNavigatorBottom.addTab(context.cfg.gs("Navigator.scrollPane.Log.tab.title"), scrollPaneLog);
                        tabbedPaneNavigatorBottom.setMnemonicAt(0, context.cfg.gs("Navigator.scrollPaneLog.tab.mnemonic_2").charAt(0));

                        //======== scrollPaneProperties ========
                        {
                            scrollPaneProperties.setFocusable(false);
                            scrollPaneProperties.setMinimumSize(new Dimension(0, 0));

                            //---- textAreaProperties ----
                            textAreaProperties.setEditable(false);
                            textAreaProperties.setMinimumSize(new Dimension(0, 0));
                            textAreaProperties.setContentType("text/html");
                            scrollPaneProperties.setViewportView(textAreaProperties);
                        }
                        tabbedPaneNavigatorBottom.addTab(context.cfg.gs("Navigator.scrollPane.Properties.tab.title"), scrollPaneProperties);
                        tabbedPaneNavigatorBottom.setMnemonicAt(1, context.cfg.gs("Navigator.scrollPaneProperties.tab.mnemonic").charAt(0));
                    }
                    splitPaneBrowser.setBottomComponent(tabbedPaneNavigatorBottom);
                }
                tabbedPaneMain.addTab(context.cfg.gs("Navigator.splitPane.Browser.tab.title"), splitPaneBrowser);
                tabbedPaneMain.setMnemonicAt(0, context.cfg.gs("Navigator.splitPane.Browser.tab.mnemonic").charAt(0));

                //======== panelLibraries ========
                {
                    panelLibraries.setFocusCycleRoot(true);
                    panelLibraries.setLayout(new BorderLayout());

                    //======== panelLibsTop ========
                    {
                        panelLibsTop.setMinimumSize(new Dimension(140, 38));
                        panelLibsTop.setPreferredSize(new Dimension(614, 38));
                        panelLibsTop.setLayout(new BorderLayout());

                        //======== panelTopButtons ========
                        {
                            panelTopButtons.setMinimumSize(new Dimension(140, 38));
                            panelTopButtons.setLayout(new FlowLayout(FlowLayout.LEFT, 2, 4));

                            //---- hSpacer7 ----
                            hSpacer7.setPreferredSize(new Dimension(1, 10));
                            hSpacer7.setMinimumSize(new Dimension(1, 10));
                            panelTopButtons.add(hSpacer7);

                            //---- buttonNew ----
                            buttonNew.setText(context.cfg.gs("Navigator.buttonNew.text"));
                            buttonNew.setMnemonic(context.cfg.gs("Navigator.buttonNew.mnemonic").charAt(0));
                            buttonNew.setToolTipText(context.cfg.gs("Navigator.buttonNew.toolTipText"));
                            buttonNew.setPreferredSize(new Dimension(78, 31));
                            buttonNew.setMinimumSize(new Dimension(78, 31));
                            buttonNew.setMaximumSize(new Dimension(78, 31));
                            panelTopButtons.add(buttonNew);

                            //---- buttonCopy ----
                            buttonCopy.setText(context.cfg.gs("Navigator.buttonCopy.text"));
                            buttonCopy.setMnemonic(context.cfg.gs("Navigator.buttonCopy.mnemonic").charAt(0));
                            buttonCopy.setToolTipText(context.cfg.gs("Navigator.buttonCopy.toolTipText"));
                            panelTopButtons.add(buttonCopy);

                            //---- buttonDelete ----
                            buttonDelete.setText(context.cfg.gs("Navigator.buttonDelete.text"));
                            buttonDelete.setMnemonic(context.cfg.gs("Navigator.buttonDelete.mnemonic").charAt(0));
                            buttonDelete.setToolTipText(context.cfg.gs("Navigator.buttonDelete.toolTipText"));
                            panelTopButtons.add(buttonDelete);

                            //---- hSpacer10 ----
                            hSpacer10.setPreferredSize(new Dimension(4, 10));
                            hSpacer10.setMinimumSize(new Dimension(4, 10));
                            panelTopButtons.add(hSpacer10);

                            //---- dynamicLabel ----
                            dynamicLabel.setText(context.cfg.gs("Libraries.dynamic"));
                            panelTopButtons.add(dynamicLabel);
                        }
                        panelLibsTop.add(panelTopButtons, BorderLayout.WEST);

                        //======== panelHelp ========
                        {
                            panelHelp.setPreferredSize(new Dimension(40, 38));
                            panelHelp.setMinimumSize(new Dimension(0, 38));
                            panelHelp.setLayout(new FlowLayout(FlowLayout.RIGHT, 4, 4));

                            //---- labelLibrariesHelp ----
                            labelLibrariesHelp.setIcon(UIManager.getIcon("OptionPane.informationIcon"));
                            labelLibrariesHelp.setPreferredSize(new Dimension(32, 30));
                            labelLibrariesHelp.setMinimumSize(new Dimension(32, 30));
                            labelLibrariesHelp.setMaximumSize(new Dimension(32, 30));
                            labelLibrariesHelp.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                            labelLibrariesHelp.setIconTextGap(0);
                            labelLibrariesHelp.setToolTipText(context.cfg.gs("Navigator.labelLibrariesHelp.toolTipText"));
                            panelHelp.add(labelLibrariesHelp);
                        }
                        panelLibsTop.add(panelHelp, BorderLayout.EAST);
                    }
                    panelLibraries.add(panelLibsTop, BorderLayout.NORTH);

                    //======== splitPaneLibs ========
                    {
                        splitPaneLibs.setDividerLocation(142);
                        splitPaneLibs.setLastDividerLocation(142);
                        splitPaneLibs.setResizeWeight(1.0);
                        splitPaneLibs.setMinimumSize(new Dimension(10, 80));

                        //======== scrollPaneConfig ========
                        {
                            scrollPaneConfig.setMinimumSize(new Dimension(42, 16));
                            scrollPaneConfig.setPreferredSize(new Dimension(142, 146));
                            scrollPaneConfig.setName("librariesConfigScroll");

                            //---- librariesConfigItems ----
                            librariesConfigItems.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
                            librariesConfigItems.setShowVerticalLines(false);
                            librariesConfigItems.setFillsViewportHeight(true);
                            librariesConfigItems.setShowHorizontalLines(false);
                            librariesConfigItems.setName("librariesConfig");
                            librariesConfigItems.setMinimumSize(new Dimension(42, 40));
                            scrollPaneConfig.setViewportView(librariesConfigItems);
                        }
                        splitPaneLibs.setLeftComponent(scrollPaneConfig);

                        //======== panelOptions ========
                        {
                            panelOptions.setMinimumSize(new Dimension(0, 78));
                            panelOptions.setLayout(new BorderLayout());

                            //======== panelControls ========
                            {
                                panelControls.setLayout(new BorderLayout());

                                //======== topType ========
                                {
                                    topType.setEnabled(false);
                                    topType.setVisible(false);
                                    topType.setLayout(new BorderLayout());

                                    //---- vSpacer0 ----
                                    vSpacer0.setPreferredSize(new Dimension(10, 2));
                                    vSpacer0.setMinimumSize(new Dimension(10, 2));
                                    vSpacer0.setMaximumSize(new Dimension(10, 2));
                                    topType.add(vSpacer0, BorderLayout.NORTH);

                                    //======== panelLibraryType ========
                                    {
                                        panelLibraryType.setLayout(new BoxLayout(panelLibraryType, BoxLayout.X_AXIS));

                                        //---- hSpacer3 ----
                                        hSpacer3.setPreferredSize(new Dimension(4, 10));
                                        hSpacer3.setMinimumSize(new Dimension(4, 12));
                                        hSpacer3.setMaximumSize(new Dimension(4, 32767));
                                        panelLibraryType.add(hSpacer3);

                                        //---- labelLibaryType ----
                                        labelLibaryType.setText("Library");
                                        labelLibaryType.setMaximumSize(new Dimension(110, 16));
                                        labelLibaryType.setFont(labelLibaryType.getFont().deriveFont(labelLibaryType.getFont().getStyle() | Font.BOLD, labelLibaryType.getFont().getSize() + 1f));
                                        labelLibaryType.setPreferredSize(new Dimension(110, 16));
                                        labelLibaryType.setMinimumSize(new Dimension(110, 16));
                                        panelLibraryType.add(labelLibaryType);
                                    }
                                    topType.add(panelLibraryType, BorderLayout.WEST);

                                    //======== panelCardBox ========
                                    {
                                        panelCardBox.setLayout(new BoxLayout(panelCardBox, BoxLayout.Y_AXIS));

                                        //---- vSpacer3 ----
                                        vSpacer3.setMinimumSize(new Dimension(12, 2));
                                        vSpacer3.setMaximumSize(new Dimension(32767, 2));
                                        vSpacer3.setPreferredSize(new Dimension(10, 2));
                                        panelCardBox.add(vSpacer3);
                                        panelCardBox.add(separator13);

                                        //---- vSpacer4 ----
                                        vSpacer4.setMinimumSize(new Dimension(12, 2));
                                        vSpacer4.setMaximumSize(new Dimension(32767, 2));
                                        vSpacer4.setPreferredSize(new Dimension(10, 2));
                                        panelCardBox.add(vSpacer4);
                                    }
                                    topType.add(panelCardBox, BorderLayout.SOUTH);
                                }
                                panelControls.add(topType, BorderLayout.NORTH);
                            }
                            panelOptions.add(panelControls, BorderLayout.NORTH);

                            //======== tabbedPaneLibrarySpaces ========
                            {

                                //======== scrollPaneGeneral ========
                                {

                                    //======== generalOptions ========
                                    {
                                        generalOptions.setLayout(new CardLayout());

                                        //======== panelGettingStartedCard ========
                                        {
                                            panelGettingStartedCard.setLayout(new BorderLayout());

                                            //---- labelOperationGettingStarted ----
                                            labelOperationGettingStarted.setText(context.cfg.gs("Navigator.labelOperationGettingStarted.text"));
                                            labelOperationGettingStarted.setFont(labelOperationGettingStarted.getFont().deriveFont(labelOperationGettingStarted.getFont().getStyle() | Font.BOLD));
                                            labelOperationGettingStarted.setHorizontalAlignment(SwingConstants.CENTER);
                                            panelGettingStartedCard.add(labelOperationGettingStarted, BorderLayout.CENTER);
                                        }
                                        generalOptions.add(panelGettingStartedCard, "cardGettingStarted");

                                        //======== panelLibraryCard ========
                                        {
                                            panelLibraryCard.setLayout(new GridBagLayout());
                                            ((GridBagLayout)panelLibraryCard.getLayout()).columnWidths = new int[] {0, 190, 16, 0, 24};
                                            ((GridBagLayout)panelLibraryCard.getLayout()).rowHeights = new int[] {0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
                                            ((GridBagLayout)panelLibraryCard.getLayout()).rowWeights = new double[] {0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.0E-4};

                                            //---- hSpacer4 ----
                                            hSpacer4.setMinimumSize(new Dimension(0, 0));
                                            hSpacer4.setPreferredSize(new Dimension(154, 10));
                                            panelLibraryCard.add(hSpacer4, new GridBagConstraints(0, 0, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- hSpacer6 ----
                                            hSpacer6.setMinimumSize(new Dimension(0, 0));
                                            hSpacer6.setPreferredSize(new Dimension(240, 10));
                                            panelLibraryCard.add(hSpacer6, new GridBagConstraints(1, 0, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- vSpacer6 ----
                                            vSpacer6.setPreferredSize(new Dimension(10, 8));
                                            vSpacer6.setMinimumSize(new Dimension(2, 1));
                                            vSpacer6.setMaximumSize(new Dimension(32767, 8));
                                            panelLibraryCard.add(vSpacer6, new GridBagConstraints(2, 0, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- hSpacer5 ----
                                            hSpacer5.setMinimumSize(new Dimension(0, 0));
                                            hSpacer5.setPreferredSize(new Dimension(154, 10));
                                            panelLibraryCard.add(hSpacer5, new GridBagConstraints(3, 0, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- label1 ----
                                            label1.setText(context.cfg.gs("Navigator.labelPath.text"));
                                            panelLibraryCard.add(label1, new GridBagConstraints(0, 1, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- textFieldPath ----
                                            textFieldPath.setEditable(false);
                                            panelLibraryCard.add(textFieldPath, new GridBagConstraints(1, 1, 3, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- labelKey ----
                                            labelKey.setText(context.cfg.gs("Navigator.labelKey.text"));
                                            panelLibraryCard.add(labelKey, new GridBagConstraints(0, 2, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- textFieldKey ----
                                            textFieldKey.setName("key");
                                            textFieldKey.setToolTipText(context.cfg.gs("Navigator.textFieldKey.toolTipText"));
                                            panelLibraryCard.add(textFieldKey, new GridBagConstraints(1, 2, 3, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- vSpacer33 ----
                                            vSpacer33.setMinimumSize(new Dimension(10, 30));
                                            vSpacer33.setPreferredSize(new Dimension(20, 30));
                                            vSpacer33.setMaximumSize(new Dimension(20, 30));
                                            panelLibraryCard.add(vSpacer33, new GridBagConstraints(2, 2, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- buttonLibraryGenerateKey ----
                                            buttonLibraryGenerateKey.setText("...");
                                            buttonLibraryGenerateKey.setFont(buttonLibraryGenerateKey.getFont().deriveFont(buttonLibraryGenerateKey.getFont().getStyle() | Font.BOLD));
                                            buttonLibraryGenerateKey.setMaximumSize(new Dimension(32, 24));
                                            buttonLibraryGenerateKey.setMinimumSize(new Dimension(32, 24));
                                            buttonLibraryGenerateKey.setPreferredSize(new Dimension(32, 24));
                                            buttonLibraryGenerateKey.setVerticalTextPosition(SwingConstants.TOP);
                                            buttonLibraryGenerateKey.setIconTextGap(0);
                                            buttonLibraryGenerateKey.setHorizontalTextPosition(SwingConstants.LEADING);
                                            buttonLibraryGenerateKey.setActionCommand("generateUUID");
                                            buttonLibraryGenerateKey.setToolTipText(context.cfg.gs("Navigator.buttonLibraryGenerateKey.toolTipText"));
                                            buttonLibraryGenerateKey.setName("generate");
                                            panelLibraryCard.add(buttonLibraryGenerateKey, new GridBagConstraints(4, 2, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.WEST, GridBagConstraints.VERTICAL,
                                                new Insets(0, 0, 4, 0), 0, 0));

                                            //---- labelHost ----
                                            labelHost.setText(context.cfg.gs("Navigator.labelHost.text"));
                                            panelLibraryCard.add(labelHost, new GridBagConstraints(0, 3, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- textFieldHost ----
                                            textFieldHost.setName("host");
                                            textFieldHost.setToolTipText(context.cfg.gs("Navigator.textFieldHost.toolTipText"));
                                            panelLibraryCard.add(textFieldHost, new GridBagConstraints(1, 3, 3, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- vSpacer34 ----
                                            vSpacer34.setMinimumSize(new Dimension(10, 30));
                                            vSpacer34.setPreferredSize(new Dimension(20, 30));
                                            vSpacer34.setMaximumSize(new Dimension(20, 30));
                                            panelLibraryCard.add(vSpacer34, new GridBagConstraints(2, 3, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- labelListen ----
                                            labelListen.setText(context.cfg.gs("Navigator.labelListen.text"));
                                            panelLibraryCard.add(labelListen, new GridBagConstraints(0, 4, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- textFieldListen ----
                                            textFieldListen.setName("listen");
                                            textFieldListen.setToolTipText(context.cfg.gs("Navigator.textFieldListen.toolTipText"));
                                            panelLibraryCard.add(textFieldListen, new GridBagConstraints(1, 4, 3, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- vSpacer35 ----
                                            vSpacer35.setMinimumSize(new Dimension(10, 30));
                                            vSpacer35.setPreferredSize(new Dimension(20, 30));
                                            vSpacer35.setMaximumSize(new Dimension(20, 30));
                                            panelLibraryCard.add(vSpacer35, new GridBagConstraints(2, 4, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- labelTimeout ----
                                            labelTimeout.setText(context.cfg.gs("Navigator.labelTimeout.text"));
                                            panelLibraryCard.add(labelTimeout, new GridBagConstraints(0, 5, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- textFieldTimeout ----
                                            textFieldTimeout.setName("timeout");
                                            textFieldTimeout.setToolTipText(context.cfg.gs("Navigator.textFieldTimeout.toolTipText"));
                                            panelLibraryCard.add(textFieldTimeout, new GridBagConstraints(1, 5, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.WEST, GridBagConstraints.VERTICAL,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- vSpacer36 ----
                                            vSpacer36.setMinimumSize(new Dimension(10, 30));
                                            vSpacer36.setPreferredSize(new Dimension(20, 30));
                                            vSpacer36.setMaximumSize(new Dimension(20, 30));
                                            panelLibraryCard.add(vSpacer36, new GridBagConstraints(2, 5, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- labelFlavor ----
                                            labelFlavor.setText(context.cfg.gs("Navigator.labelFlavor.text"));
                                            panelLibraryCard.add(labelFlavor, new GridBagConstraints(0, 6, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- comboBoxFlavor ----
                                            comboBoxFlavor.setModel(new DefaultComboBoxModel<>(new String[] {
                                                "Linux",
                                                "Mac",
                                                "Windows"
                                            }));
                                            comboBoxFlavor.setName("flavor");
                                            comboBoxFlavor.setToolTipText(context.cfg.gs("Navigator.comboBoxFlavor.toolTipText"));
                                            panelLibraryCard.add(comboBoxFlavor, new GridBagConstraints(1, 6, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.WEST, GridBagConstraints.VERTICAL,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- vSpacer37 ----
                                            vSpacer37.setMinimumSize(new Dimension(10, 30));
                                            vSpacer37.setPreferredSize(new Dimension(20, 30));
                                            vSpacer37.setMaximumSize(new Dimension(20, 30));
                                            panelLibraryCard.add(vSpacer37, new GridBagConstraints(2, 6, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- labelCase ----
                                            labelCase.setText(context.cfg.gs("Navigator.labelCase.text"));
                                            panelLibraryCard.add(labelCase, new GridBagConstraints(0, 7, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- checkBoxCase ----
                                            checkBoxCase.setName("case");
                                            checkBoxCase.setToolTipText(context.cfg.gs("Navigator.checkBoxCase.toolTipText"));
                                            panelLibraryCard.add(checkBoxCase, new GridBagConstraints(1, 7, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- vSpacer38 ----
                                            vSpacer38.setMinimumSize(new Dimension(10, 30));
                                            vSpacer38.setPreferredSize(new Dimension(20, 30));
                                            vSpacer38.setMaximumSize(new Dimension(20, 30));
                                            panelLibraryCard.add(vSpacer38, new GridBagConstraints(2, 7, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- labelTempDated ----
                                            labelTempDated.setText(context.cfg.gs("Navigator.labelTempDated.text"));
                                            panelLibraryCard.add(labelTempDated, new GridBagConstraints(0, 8, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- checkBoxTempDated ----
                                            checkBoxTempDated.setName("tempdated");
                                            checkBoxTempDated.setToolTipText(context.cfg.gs("Navigator.checkBoxTempDated.toolTipText"));
                                            panelLibraryCard.add(checkBoxTempDated, new GridBagConstraints(1, 8, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- vSpacer42 ----
                                            vSpacer42.setMinimumSize(new Dimension(10, 30));
                                            vSpacer42.setPreferredSize(new Dimension(20, 30));
                                            vSpacer42.setMaximumSize(new Dimension(20, 30));
                                            panelLibraryCard.add(vSpacer42, new GridBagConstraints(2, 8, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- labelTempLocation ----
                                            labelTempLocation.setText(context.cfg.gs("Navigator.labelTempLocation.text"));
                                            panelLibraryCard.add(labelTempLocation, new GridBagConstraints(0, 9, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 8), 0, 0));

                                            //---- textFieldTempLocation ----
                                            textFieldTempLocation.setMaximumSize(new Dimension(240, 2147483647));
                                            textFieldTempLocation.setName("templocation");
                                            textFieldTempLocation.setToolTipText(context.cfg.gs("Navigator.textFieldTempLocation.toolTipText"));
                                            panelLibraryCard.add(textFieldTempLocation, new GridBagConstraints(1, 9, 3, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- vSpacer39 ----
                                            vSpacer39.setMinimumSize(new Dimension(10, 30));
                                            vSpacer39.setPreferredSize(new Dimension(20, 30));
                                            vSpacer39.setMaximumSize(new Dimension(20, 30));
                                            panelLibraryCard.add(vSpacer39, new GridBagConstraints(2, 9, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- buttonLibrarySelectTempLocation ----
                                            buttonLibrarySelectTempLocation.setText("...");
                                            buttonLibrarySelectTempLocation.setFont(buttonLibrarySelectTempLocation.getFont().deriveFont(buttonLibrarySelectTempLocation.getFont().getStyle() | Font.BOLD));
                                            buttonLibrarySelectTempLocation.setMaximumSize(new Dimension(32, 24));
                                            buttonLibrarySelectTempLocation.setMinimumSize(new Dimension(32, 24));
                                            buttonLibrarySelectTempLocation.setPreferredSize(new Dimension(32, 24));
                                            buttonLibrarySelectTempLocation.setVerticalTextPosition(SwingConstants.TOP);
                                            buttonLibrarySelectTempLocation.setIconTextGap(0);
                                            buttonLibrarySelectTempLocation.setHorizontalTextPosition(SwingConstants.LEADING);
                                            buttonLibrarySelectTempLocation.setActionCommand("generateUUID");
                                            buttonLibrarySelectTempLocation.setToolTipText(context.cfg.gs("Navigator.buttonLibrarySelectTempLocation.toolTipText"));
                                            buttonLibrarySelectTempLocation.setName("tempLocation");
                                            panelLibraryCard.add(buttonLibrarySelectTempLocation, new GridBagConstraints(4, 9, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.WEST, GridBagConstraints.VERTICAL,
                                                new Insets(0, 0, 4, 0), 0, 0));

                                            //---- labelTerminalAllosed ----
                                            labelTerminalAllosed.setText(context.cfg.gs("Navigator.labelTerminalAllowed.text"));
                                            panelLibraryCard.add(labelTerminalAllosed, new GridBagConstraints(0, 10, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- checkBoxTerminalAllowed ----
                                            checkBoxTerminalAllowed.setName("terminalallowed");
                                            checkBoxTerminalAllowed.setToolTipText(context.cfg.gs("Navigator.checkBoxTerminalAllowed.toolTipText"));
                                            panelLibraryCard.add(checkBoxTerminalAllowed, new GridBagConstraints(1, 10, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- vSpacer40 ----
                                            vSpacer40.setMinimumSize(new Dimension(10, 30));
                                            vSpacer40.setPreferredSize(new Dimension(20, 30));
                                            vSpacer40.setMaximumSize(new Dimension(20, 30));
                                            panelLibraryCard.add(vSpacer40, new GridBagConstraints(2, 10, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- labelIgnores ----
                                            labelIgnores.setText(context.cfg.gs("Navigator.labelIgnores.text"));
                                            panelLibraryCard.add(labelIgnores, new GridBagConstraints(0, 11, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //======== panelLibrariesIgnorePatternsBox ========
                                            {
                                                panelLibrariesIgnorePatternsBox.setPreferredSize(new Dimension(120, 126));
                                                panelLibrariesIgnorePatternsBox.setMinimumSize(new Dimension(120, 120));
                                                panelLibrariesIgnorePatternsBox.setLayout(new BoxLayout(panelLibrariesIgnorePatternsBox, BoxLayout.Y_AXIS));

                                                //======== scrollPaneLibrariesIgnorePatterns ========
                                                {
                                                    scrollPaneLibrariesIgnorePatterns.setPreferredSize(new Dimension(43, 134));

                                                    //---- listLibrariesIgnorePatterns ----
                                                    listLibrariesIgnorePatterns.setName("ignorepatterns");
                                                    listLibrariesIgnorePatterns.setVisibleRowCount(5);
                                                    listLibrariesIgnorePatterns.setModel(new AbstractListModel<String>() {
                                                        String[] values = {
                                                            "Item 1",
                                                            "Item 2",
                                                            "Item 3",
                                                            "Item 4",
                                                            "Item 5",
                                                            "Item 6"
                                                        };
                                                        @Override
                                                        public int getSize() { return values.length; }
                                                        @Override
                                                        public String getElementAt(int i) { return values[i]; }
                                                    });
                                                    listLibrariesIgnorePatterns.setToolTipText(context.cfg.gs("Navigator.listLibrariesIgnorePatterns.toolTipText"));
                                                    listLibrariesIgnorePatterns.setPreferredSize(null);
                                                    listLibrariesIgnorePatterns.setMinimumSize(null);
                                                    listLibrariesIgnorePatterns.setMaximumSize(null);
                                                    scrollPaneLibrariesIgnorePatterns.setViewportView(listLibrariesIgnorePatterns);
                                                }
                                                panelLibrariesIgnorePatternsBox.add(scrollPaneLibrariesIgnorePatterns);

                                                //======== panelLibrariesIgnorePatternsButtons ========
                                                {
                                                    panelLibrariesIgnorePatternsButtons.setLayout(new FlowLayout(FlowLayout.LEFT, 4, 2));

                                                    //---- buttonLibrariesAddIgnore ----
                                                    buttonLibrariesAddIgnore.setText(context.cfg.gs("Navigator.buttonLibrariesAddIgnore.text"));
                                                    buttonLibrariesAddIgnore.setFont(buttonLibrariesAddIgnore.getFont().deriveFont(buttonLibrariesAddIgnore.getFont().getSize() - 2f));
                                                    buttonLibrariesAddIgnore.setPreferredSize(new Dimension(78, 24));
                                                    buttonLibrariesAddIgnore.setMinimumSize(new Dimension(78, 24));
                                                    buttonLibrariesAddIgnore.setMaximumSize(new Dimension(78, 24));
                                                    buttonLibrariesAddIgnore.setMnemonic(context.cfg.gs("Navigator.buttonLibrariesAddIgnore.mnemonic").charAt(0));
                                                    buttonLibrariesAddIgnore.setToolTipText(context.cfg.gs("Navigator.buttonLibrariesAddIgnore.toolTipText"));
                                                    buttonLibrariesAddIgnore.setName("addincexc");
                                                    buttonLibrariesAddIgnore.setMargin(new Insets(0, -10, 0, -10));
                                                    panelLibrariesIgnorePatternsButtons.add(buttonLibrariesAddIgnore);

                                                    //---- buttonLibrariesRemoveIgnore ----
                                                    buttonLibrariesRemoveIgnore.setText(context.cfg.gs("Navigator.buttonLibrariesRemoveIgnore.text"));
                                                    buttonLibrariesRemoveIgnore.setFont(buttonLibrariesRemoveIgnore.getFont().deriveFont(buttonLibrariesRemoveIgnore.getFont().getSize() - 2f));
                                                    buttonLibrariesRemoveIgnore.setPreferredSize(new Dimension(78, 24));
                                                    buttonLibrariesRemoveIgnore.setMinimumSize(new Dimension(78, 24));
                                                    buttonLibrariesRemoveIgnore.setMaximumSize(new Dimension(78, 24));
                                                    buttonLibrariesRemoveIgnore.setMnemonic(context.cfg.gs("Navigator.buttonLibrariesRemoveIgnore.mnemonic").charAt(0));
                                                    buttonLibrariesRemoveIgnore.setToolTipText(context.cfg.gs("Navigator.buttonLibrariesRemoveIgnore.toolTipText"));
                                                    buttonLibrariesRemoveIgnore.setName("removeincexc");
                                                    buttonLibrariesRemoveIgnore.setMargin(new Insets(0, -10, 0, -10));
                                                    panelLibrariesIgnorePatternsButtons.add(buttonLibrariesRemoveIgnore);
                                                }
                                                panelLibrariesIgnorePatternsBox.add(panelLibrariesIgnorePatternsButtons);
                                            }
                                            panelLibraryCard.add(panelLibrariesIgnorePatternsBox, new GridBagConstraints(1, 11, 3, 5, 0.0, 0.0,
                                                GridBagConstraints.NORTH, GridBagConstraints.HORIZONTAL,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- vSpacer41 ----
                                            vSpacer41.setMinimumSize(new Dimension(10, 30));
                                            vSpacer41.setPreferredSize(new Dimension(20, 30));
                                            vSpacer41.setMaximumSize(new Dimension(20, 30));
                                            panelLibraryCard.add(vSpacer41, new GridBagConstraints(2, 11, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- labelEmailAddr ----
                                            labelEmailAddr.setText(context.cfg.gs("Navigator.labelEmailAddr.text"));
                                            panelLibraryCard.add(labelEmailAddr, new GridBagConstraints(0, 16, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- textFieldEmailAddr ----
                                            textFieldEmailAddr.setName("email");
                                            textFieldEmailAddr.setToolTipText(context.cfg.gs("Navigator.textFieldEmailAddr.toolTipText"));
                                            panelLibraryCard.add(textFieldEmailAddr, new GridBagConstraints(1, 16, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- vSpacer44 ----
                                            vSpacer44.setMinimumSize(new Dimension(10, 30));
                                            vSpacer44.setPreferredSize(new Dimension(20, 30));
                                            vSpacer44.setMaximumSize(new Dimension(20, 30));
                                            panelLibraryCard.add(vSpacer44, new GridBagConstraints(2, 16, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- labelMismatches ----
                                            labelMismatches.setText(context.cfg.gs("Navigator.labelMismatches.text"));
                                            panelLibraryCard.add(labelMismatches, new GridBagConstraints(3, 16, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- checkBoxMismatches ----
                                            checkBoxMismatches.setToolTipText(context.cfg.gs("Navigator.checkBoxMismatches.toolTipText"));
                                            checkBoxMismatches.setName("mismatches");
                                            panelLibraryCard.add(checkBoxMismatches, new GridBagConstraints(4, 16, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.WEST, GridBagConstraints.VERTICAL,
                                                new Insets(0, 0, 4, 0), 0, 0));

                                            //---- labelFormat ----
                                            labelFormat.setText(context.cfg.gs("Navigator.labelFormat.text"));
                                            panelLibraryCard.add(labelFormat, new GridBagConstraints(0, 17, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- comboBoxFormat ----
                                            comboBoxFormat.setToolTipText(context.cfg.gs("Navigator.comboBoxFormat.toolTipText"));
                                            comboBoxFormat.setModel(new DefaultComboBoxModel<>(new String[] {
                                                "HTML",
                                                "Text"
                                            }));
                                            comboBoxFormat.setName("format");
                                            panelLibraryCard.add(comboBoxFormat, new GridBagConstraints(1, 17, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.WEST, GridBagConstraints.VERTICAL,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- vSpacer43 ----
                                            vSpacer43.setMinimumSize(new Dimension(10, 30));
                                            vSpacer43.setPreferredSize(new Dimension(20, 30));
                                            vSpacer43.setMaximumSize(new Dimension(20, 30));
                                            panelLibraryCard.add(vSpacer43, new GridBagConstraints(2, 17, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- labelWhatsNew ----
                                            labelWhatsNew.setText(context.cfg.gs("Navigator.labelWhatsNew.text"));
                                            panelLibraryCard.add(labelWhatsNew, new GridBagConstraints(3, 17, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- checkBoxWhatsNew ----
                                            checkBoxWhatsNew.setToolTipText(context.cfg.gs("Navigator.checkBoxWhatsNew.toolTipText"));
                                            checkBoxWhatsNew.setName("whatsnew");
                                            panelLibraryCard.add(checkBoxWhatsNew, new GridBagConstraints(4, 17, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.WEST, GridBagConstraints.VERTICAL,
                                                new Insets(0, 0, 4, 0), 0, 0));

                                            //---- labelSkipOffline ----
                                            labelSkipOffline.setText(context.cfg.gs("Navigator.labelSkipOffline.text"));
                                            panelLibraryCard.add(labelSkipOffline, new GridBagConstraints(0, 18, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));

                                            //---- checkBoxSkipOffline ----
                                            checkBoxSkipOffline.setName("skipoffline");
                                            checkBoxSkipOffline.setToolTipText(context.cfg.gs("Navigator.checkBoxSkipOffline.toolTipText"));
                                            panelLibraryCard.add(checkBoxSkipOffline, new GridBagConstraints(1, 18, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 4, 4), 0, 0));
                                        }
                                        generalOptions.add(panelLibraryCard, "Library");

                                        //======== panelXCard ========
                                        {
                                            panelXCard.addComponentListener(new ComponentAdapter() {
                                                @Override
                                                public void componentShown(ComponentEvent e) {
                                                    cardShown(e);
                                                }
                                            });
                                            panelXCard.setLayout(new GridBagLayout());
                                            ((GridBagLayout)panelXCard.getLayout()).rowHeights = new int[] {0, 0, 0, 0};
                                            ((GridBagLayout)panelXCard.getLayout()).rowWeights = new double[] {0.0, 0.0, 0.0, 1.0E-4};
                                        }
                                        generalOptions.add(panelXCard, "cardX");

                                        //======== panelYCard ========
                                        {
                                            panelYCard.addComponentListener(new ComponentAdapter() {
                                                @Override
                                                public void componentShown(ComponentEvent e) {
                                                    cardShown(e);
                                                }
                                            });
                                            panelYCard.setLayout(new GridBagLayout());
                                            ((GridBagLayout)panelYCard.getLayout()).rowHeights = new int[] {0, 0, 0, 0};
                                            ((GridBagLayout)panelYCard.getLayout()).rowWeights = new double[] {0.0, 0.0, 0.0, 1.0E-4};
                                        }
                                        generalOptions.add(panelYCard, "cardY");
                                    }
                                    scrollPaneGeneral.setViewportView(generalOptions);
                                }
                                tabbedPaneLibrarySpaces.addTab(context.cfg.gs("Navigator.generalTab.title"), scrollPaneGeneral);
                                tabbedPaneLibrarySpaces.setMnemonicAt(0, context.cfg.gs("Navigator.generalTab.mnemonic").charAt(0));

                                //======== locationsTab ========
                                {
                                    locationsTab.setLayout(new BorderLayout());

                                    //======== scrollPaneLocations ========
                                    {

                                        //---- tableLocations ----
                                        tableLocations.setFillsViewportHeight(true);
                                        tableLocations.setShowHorizontalLines(false);
                                        tableLocations.setShowVerticalLines(false);
                                        tableLocations.setName("tableLocations");
                                        scrollPaneLocations.setViewportView(tableLocations);
                                    }
                                    locationsTab.add(scrollPaneLocations, BorderLayout.CENTER);

                                    //======== panelLocButtons ========
                                    {
                                        panelLocButtons.setLayout(new FlowLayout(FlowLayout.LEFT, 4, 2));

                                        //---- buttonAddLocation ----
                                        buttonAddLocation.setText(context.cfg.gs("Navigator.buttonAddLocation.text"));
                                        buttonAddLocation.setFont(buttonAddLocation.getFont().deriveFont(buttonAddLocation.getFont().getSize() - 2f));
                                        buttonAddLocation.setPreferredSize(new Dimension(78, 24));
                                        buttonAddLocation.setMinimumSize(new Dimension(78, 24));
                                        buttonAddLocation.setMaximumSize(new Dimension(78, 24));
                                        buttonAddLocation.setMnemonic(context.cfg.gs("Navigator.buttonAddLocation.mnemonic_2").charAt(0));
                                        buttonAddLocation.setToolTipText(context.cfg.gs("Navigator.buttonAddLocation.toolTipText"));
                                        buttonAddLocation.setMargin(new Insets(0, -10, 0, -10));
                                        buttonAddLocation.setName("selectlocation");
                                        panelLocButtons.add(buttonAddLocation);

                                        //---- buttonRemoveLocation ----
                                        buttonRemoveLocation.setText(context.cfg.gs("Navigator.buttonRemoveLocation.text"));
                                        buttonRemoveLocation.setFont(buttonRemoveLocation.getFont().deriveFont(buttonRemoveLocation.getFont().getSize() - 2f));
                                        buttonRemoveLocation.setPreferredSize(new Dimension(78, 24));
                                        buttonRemoveLocation.setMinimumSize(new Dimension(78, 24));
                                        buttonRemoveLocation.setMaximumSize(new Dimension(78, 24));
                                        buttonRemoveLocation.setMnemonic(context.cfg.gs("Navigator.buttonRemoveLocation.mnemonic").charAt(0));
                                        buttonRemoveLocation.setToolTipText(context.cfg.gs("Navigator.buttonRemoveLocation.toolTipText"));
                                        buttonRemoveLocation.setMargin(new Insets(0, -10, 0, -10));
                                        panelLocButtons.add(buttonRemoveLocation);
                                    }
                                    locationsTab.add(panelLocButtons, BorderLayout.SOUTH);
                                }
                                tabbedPaneLibrarySpaces.addTab(context.cfg.gs("Navigator.locationsTab.tab.title"), locationsTab);
                                tabbedPaneLibrarySpaces.setMnemonicAt(1, context.cfg.gs("Navigator.locationsTab.tab.mnemonic").charAt(0));

                                //======== bibliographyTab ========
                                {
                                    bibliographyTab.setLayout(new BorderLayout());

                                    //======== splitPanelBiblio ========
                                    {
                                        splitPanelBiblio.setDividerLocation(201);
                                        splitPanelBiblio.setMinimumSize(new Dimension(10, 89));

                                        //======== panelBiblioLibraries ========
                                        {
                                            panelBiblioLibraries.setPreferredSize(new Dimension(200, 40));
                                            panelBiblioLibraries.setMinimumSize(new Dimension(42, 40));
                                            panelBiblioLibraries.setLayout(new GridBagLayout());
                                            ((GridBagLayout)panelBiblioLibraries.getLayout()).columnWidths = new int[] {200, 0};
                                            ((GridBagLayout)panelBiblioLibraries.getLayout()).rowHeights = new int[] {0, 0, 0};
                                            ((GridBagLayout)panelBiblioLibraries.getLayout()).columnWeights = new double[] {0.0, 1.0E-4};
                                            ((GridBagLayout)panelBiblioLibraries.getLayout()).rowWeights = new double[] {0.0, 0.0, 1.0E-4};

                                            //======== panelHeader ========
                                            {
                                                panelHeader.setLayout(new BorderLayout());

                                                //---- labelLibraries ----
                                                labelLibraries.setText(context.cfg.gs("Libraries.labelBiblioLibraries.text"));
                                                labelLibraries.setHorizontalAlignment(SwingConstants.LEFT);
                                                labelLibraries.setFont(labelLibraries.getFont().deriveFont(labelLibraries.getFont().getStyle() | Font.BOLD, labelLibraries.getFont().getSize() + 1f));
                                                labelLibraries.setVerticalAlignment(SwingConstants.BOTTOM);
                                                panelHeader.add(labelLibraries, BorderLayout.WEST);

                                                //---- labelMatchDates ----
                                                labelMatchDates.setText(context.cfg.gs("Navigator.labelMatchDates.text"));
                                                labelMatchDates.setHorizontalAlignment(SwingConstants.RIGHT);
                                                labelMatchDates.setFont(labelMatchDates.getFont().deriveFont(labelMatchDates.getFont().getSize() - 1f));
                                                labelMatchDates.setToolTipText(context.cfg.gs("MatchDateCell.checkBox.tooltip"));
                                                labelMatchDates.setVerticalAlignment(SwingConstants.BOTTOM);
                                                panelHeader.add(labelMatchDates, BorderLayout.EAST);
                                            }
                                            panelBiblioLibraries.add(panelHeader, new GridBagConstraints(0, 0, 1, 1, 0.0, 0.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(6, 4, 0, 2), 0, 0));

                                            //======== scrollPaneBiblioLibraries ========
                                            {
                                                scrollPaneBiblioLibraries.setMinimumSize(new Dimension(42, 20));

                                                //---- tableBiblioLibraries ----
                                                tableBiblioLibraries.setFillsViewportHeight(true);
                                                tableBiblioLibraries.setShowVerticalLines(false);
                                                tableBiblioLibraries.setShowHorizontalLines(false);
                                                tableBiblioLibraries.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
                                                tableBiblioLibraries.setMinimumSize(new Dimension(42, 40));
                                                scrollPaneBiblioLibraries.setViewportView(tableBiblioLibraries);
                                            }
                                            panelBiblioLibraries.add(scrollPaneBiblioLibraries, new GridBagConstraints(0, 1, 1, 1, 1.0, 1.0,
                                                GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                new Insets(0, 0, 0, 0), 0, 0));
                                        }
                                        splitPanelBiblio.setLeftComponent(panelBiblioLibraries);

                                        //======== panelSources ========
                                        {
                                            panelSources.setLayout(new BorderLayout());

                                            //======== panelSourcesTop ========
                                            {
                                                panelSourcesTop.setLayout(new GridBagLayout());
                                                ((GridBagLayout)panelSourcesTop.getLayout()).columnWidths = new int[] {0, 0};
                                                ((GridBagLayout)panelSourcesTop.getLayout()).rowHeights = new int[] {0, 0, 0};
                                                ((GridBagLayout)panelSourcesTop.getLayout()).columnWeights = new double[] {0.0, 1.0E-4};
                                                ((GridBagLayout)panelSourcesTop.getLayout()).rowWeights = new double[] {0.0, 0.0, 1.0E-4};

                                                //---- labelSpacer42 ----
                                                labelSpacer42.setText(" ");
                                                panelSourcesTop.add(labelSpacer42, new GridBagConstraints(0, 0, 1, 1, 0.0, 0.0,
                                                    GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                    new Insets(0, 0, 0, 0), 0, 0));

                                                //---- labelSources ----
                                                labelSources.setText(context.cfg.gs("Navigator.labelSources.text"));
                                                labelSources.setFont(labelSources.getFont().deriveFont(labelSources.getFont().getStyle() | Font.BOLD, labelSources.getFont().getSize() + 1f));
                                                labelSources.setHorizontalAlignment(SwingConstants.LEFT);
                                                labelSources.setPreferredSize(new Dimension(200, 16));
                                                labelSources.setMinimumSize(new Dimension(200, 16));
                                                panelSourcesTop.add(labelSources, new GridBagConstraints(0, 1, 1, 1, 0.0, 0.0,
                                                    GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                                    new Insets(6, 4, 0, 0), 0, 0));
                                            }
                                            panelSources.add(panelSourcesTop, BorderLayout.NORTH);

                                            //======== scrollPaneSources ========
                                            {
                                                scrollPaneSources.setMinimumSize(new Dimension(408, 20));
                                                scrollPaneSources.setViewportView(listSources);
                                            }
                                            panelSources.add(scrollPaneSources, BorderLayout.CENTER);

                                            //======== panelSourceButtons ========
                                            {
                                                panelSourceButtons.setLayout(new FlowLayout(FlowLayout.LEFT, 4, 2));

                                                //---- buttonAddSource ----
                                                buttonAddSource.setText(context.cfg.gs("Navigator.buttonAddSource.text"));
                                                buttonAddSource.setFont(buttonAddSource.getFont().deriveFont(buttonAddSource.getFont().getSize() - 2f));
                                                buttonAddSource.setPreferredSize(new Dimension(78, 24));
                                                buttonAddSource.setMinimumSize(new Dimension(78, 24));
                                                buttonAddSource.setMaximumSize(new Dimension(78, 24));
                                                buttonAddSource.setMnemonic(context.cfg.gs("Navigator.buttonAddSource.mnemonic").charAt(0));
                                                buttonAddSource.setToolTipText(context.cfg.gs("Navigator.buttonAddSource.toolTipText"));
                                                buttonAddSource.setName("addSource");
                                                buttonAddSource.setMargin(new Insets(0, -10, 0, -10));
                                                panelSourceButtons.add(buttonAddSource);

                                                //---- buttonAddMultiSource ----
                                                buttonAddMultiSource.setText(context.cfg.gs("Navigator.buttonAddMultiSource.text"));
                                                buttonAddMultiSource.setFont(buttonAddMultiSource.getFont().deriveFont(buttonAddMultiSource.getFont().getSize() - 2f));
                                                buttonAddMultiSource.setPreferredSize(new Dimension(78, 24));
                                                buttonAddMultiSource.setMinimumSize(new Dimension(78, 24));
                                                buttonAddMultiSource.setMaximumSize(new Dimension(78, 24));
                                                buttonAddMultiSource.setMnemonic(context.cfg.gs("Navigator.buttonAddMultiSource.mnemonic").charAt(0));
                                                buttonAddMultiSource.setToolTipText(context.cfg.gs("Navigator.buttonAddMultiSource.toolTipText"));
                                                buttonAddMultiSource.setName("addMultiSource");
                                                buttonAddMultiSource.setMargin(new Insets(0, -10, 0, -10));
                                                panelSourceButtons.add(buttonAddMultiSource);

                                                //---- buttonUpSource ----
                                                buttonUpSource.setText("^");
                                                buttonUpSource.setMaximumSize(new Dimension(24, 24));
                                                buttonUpSource.setMinimumSize(new Dimension(24, 24));
                                                buttonUpSource.setPreferredSize(new Dimension(24, 24));
                                                buttonUpSource.setFont(buttonUpSource.getFont().deriveFont(buttonUpSource.getFont().getSize() - 2f));
                                                buttonUpSource.setToolTipText(context.cfg.gs("Navigator.buttonUpSource.toolTipText"));
                                                panelSourceButtons.add(buttonUpSource);

                                                //---- buttonDownSource ----
                                                buttonDownSource.setText("v");
                                                buttonDownSource.setFont(buttonDownSource.getFont().deriveFont(buttonDownSource.getFont().getSize() - 2f));
                                                buttonDownSource.setMaximumSize(new Dimension(24, 24));
                                                buttonDownSource.setMinimumSize(new Dimension(24, 24));
                                                buttonDownSource.setPreferredSize(new Dimension(24, 24));
                                                buttonDownSource.setToolTipText(context.cfg.gs("Navigator.buttonDownSource.toolTipText"));
                                                panelSourceButtons.add(buttonDownSource);

                                                //---- buttonRemoveSource ----
                                                buttonRemoveSource.setText(context.cfg.gs("Navigator.buttonRemoveSource.text"));
                                                buttonRemoveSource.setFont(buttonRemoveSource.getFont().deriveFont(buttonRemoveSource.getFont().getSize() - 2f));
                                                buttonRemoveSource.setPreferredSize(new Dimension(78, 24));
                                                buttonRemoveSource.setMinimumSize(new Dimension(78, 24));
                                                buttonRemoveSource.setMaximumSize(new Dimension(78, 24));
                                                buttonRemoveSource.setMnemonic(context.cfg.gs("Navigator.buttonRemoveSource.mnemonic_2").charAt(0));
                                                buttonRemoveSource.setToolTipText(context.cfg.gs("Navigator.buttonRemoveSource.toolTipText"));
                                                buttonRemoveSource.setMargin(new Insets(0, -10, 0, -10));
                                                panelSourceButtons.add(buttonRemoveSource);
                                            }
                                            panelSources.add(panelSourceButtons, BorderLayout.SOUTH);
                                        }
                                        splitPanelBiblio.setRightComponent(panelSources);
                                    }
                                    bibliographyTab.add(splitPanelBiblio, BorderLayout.CENTER);

                                    //======== panelBiblioButtons ========
                                    {
                                        panelBiblioButtons.setLayout(new FlowLayout(FlowLayout.LEFT, 4, 2));

                                        //---- buttonAddLibrary ----
                                        buttonAddLibrary.setText(context.cfg.gs("Navigator.buttonAddLibrary.text"));
                                        buttonAddLibrary.setFont(buttonAddLibrary.getFont().deriveFont(buttonAddLibrary.getFont().getSize() - 2f));
                                        buttonAddLibrary.setPreferredSize(new Dimension(78, 24));
                                        buttonAddLibrary.setMinimumSize(new Dimension(78, 24));
                                        buttonAddLibrary.setMaximumSize(new Dimension(78, 24));
                                        buttonAddLibrary.setMnemonic(context.cfg.gs("Navigator.buttonAddLibrary.mnemonic_2").charAt(0));
                                        buttonAddLibrary.setToolTipText(context.cfg.gs("Navigator.buttonAddLibrary.toolTipText"));
                                        buttonAddLibrary.setMargin(new Insets(0, -10, 0, -10));
                                        panelBiblioButtons.add(buttonAddLibrary);

                                        //---- buttonRemoveLibrary ----
                                        buttonRemoveLibrary.setText(context.cfg.gs("Navigator.buttonRemoveLibrary.text"));
                                        buttonRemoveLibrary.setFont(buttonRemoveLibrary.getFont().deriveFont(buttonRemoveLibrary.getFont().getSize() - 2f));
                                        buttonRemoveLibrary.setPreferredSize(new Dimension(78, 24));
                                        buttonRemoveLibrary.setMinimumSize(new Dimension(78, 24));
                                        buttonRemoveLibrary.setMaximumSize(new Dimension(78, 24));
                                        buttonRemoveLibrary.setToolTipText(context.cfg.gs("Navigator.buttonRemoveLibrary.toolTipText"));
                                        buttonRemoveLibrary.setMargin(new Insets(0, -10, 0, -10));
                                        buttonRemoveLibrary.setMnemonic(context.cfg.gs("Navigator.buttonRemoveLibrary.mnemonic").charAt(0));
                                        panelBiblioButtons.add(buttonRemoveLibrary);
                                    }
                                    bibliographyTab.add(panelBiblioButtons, BorderLayout.SOUTH);
                                }
                                tabbedPaneLibrarySpaces.addTab(context.cfg.gs("Navigator.bibliographyTab.tab.title"), bibliographyTab);
                                tabbedPaneLibrarySpaces.setMnemonicAt(2, context.cfg.gs("Navigator.bibliographyTab.tab.mnemonic_2").charAt(0));

                                //======== userTab ========
                                {
                                    userTab.setLayout(new BorderLayout());

                                    //======== panelUserOptions ========
                                    {
                                        panelUserOptions.setLayout(new GridBagLayout());
                                        ((GridBagLayout)panelUserOptions.getLayout()).columnWidths = new int[] {0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
                                        ((GridBagLayout)panelUserOptions.getLayout()).rowHeights = new int[] {0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0};
                                        ((GridBagLayout)panelUserOptions.getLayout()).columnWeights = new double[] {0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.0E-4};
                                        ((GridBagLayout)panelUserOptions.getLayout()).rowWeights = new double[] {0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 1.0E-4};

                                        //---- hSpacer11 ----
                                        hSpacer11.setPreferredSize(new Dimension(4, 10));
                                        hSpacer11.setMinimumSize(new Dimension(4, 12));
                                        hSpacer11.setMaximumSize(new Dimension(4, 32767));
                                        panelUserOptions.add(hSpacer11, new GridBagConstraints(0, 0, 1, 1, 0.0, 0.0,
                                            GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                            new Insets(0, 0, 4, 4), 0, 0));

                                        //---- hSpacer13 ----
                                        hSpacer13.setPreferredSize(new Dimension(180, 10));
                                        hSpacer13.setMinimumSize(new Dimension(180, 12));
                                        panelUserOptions.add(hSpacer13, new GridBagConstraints(2, 0, 2, 1, 0.0, 0.0,
                                            GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                            new Insets(0, 0, 4, 4), 0, 0));

                                        //---- labelUserName ----
                                        labelUserName.setText(context.cfg.gs("Navigator.labelUserName.text"));
                                        panelUserOptions.add(labelUserName, new GridBagConstraints(1, 1, 1, 1, 0.0, 0.0,
                                            GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                            new Insets(0, 0, 4, 4), 0, 0));

                                        //---- textFieldUserName ----
                                        textFieldUserName.setName("userName");
                                        textFieldUserName.setMargin(new Insets(0, 6, 0, 6));
                                        textFieldUserName.setToolTipText(context.cfg.gs("Navigator.textFieldUserName.toolTipText"));
                                        panelUserOptions.add(textFieldUserName, new GridBagConstraints(2, 1, 2, 1, 0.0, 0.0,
                                            GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                            new Insets(0, 0, 4, 4), 0, 0));

                                        //---- buttonInviteUser ----
                                        buttonInviteUser.setText(context.cfg.gs("Navigator.buttonInviteUser.text"));
                                        buttonInviteUser.setToolTipText(context.cfg.gs("Navigator.buttonInviteUser.toolTipText"));
                                        panelUserOptions.add(buttonInviteUser, new GridBagConstraints(4, 1, 1, 1, 0.0, 0.0,
                                            GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                            new Insets(0, 0, 4, 4), 0, 0));

                                        //---- labelUserType ----
                                        labelUserType.setText(context.cfg.gs("Navigator.labelUserType.text"));
                                        panelUserOptions.add(labelUserType, new GridBagConstraints(1, 2, 1, 1, 0.0, 0.0,
                                            GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                            new Insets(0, 0, 4, 4), 0, 0));

                                        //---- comboBoxUserType ----
                                        comboBoxUserType.setName("userType");
                                        comboBoxUserType.setToolTipText(context.cfg.gs("Navigator.comboBoxUserType.toolTipText"));
                                        panelUserOptions.add(comboBoxUserType, new GridBagConstraints(2, 2, 2, 1, 0.0, 0.0,
                                            GridBagConstraints.WEST, GridBagConstraints.VERTICAL,
                                            new Insets(0, 0, 4, 4), 0, 0));

                                        //---- labelUserLibraries ----
                                        labelUserLibraries.setText(context.cfg.gs("Navigator.labelUserLibraries.text"));
                                        panelUserOptions.add(labelUserLibraries, new GridBagConstraints(1, 3, 1, 1, 0.0, 0.0,
                                            GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                            new Insets(0, 0, 4, 4), 0, 0));

                                        //---- comboBoxLibraries ----
                                        comboBoxLibraries.setName("userLibraries");
                                        comboBoxLibraries.setToolTipText(context.cfg.gs("Navigator.comboBoxLibraries.toolTipText"));
                                        panelUserOptions.add(comboBoxLibraries, new GridBagConstraints(2, 3, 2, 1, 0.0, 0.0,
                                            GridBagConstraints.WEST, GridBagConstraints.NONE,
                                            new Insets(0, 0, 4, 4), 0, 0));

                                        //---- buttonAddUserLibrary ----
                                        buttonAddUserLibrary.setText(context.cfg.gs("Navigator.buttonAddUserLibrary.text"));
                                        buttonAddUserLibrary.setToolTipText(context.cfg.gs("Navigator.buttonAddUserLibrary.toolTipText"));
                                        panelUserOptions.add(buttonAddUserLibrary, new GridBagConstraints(4, 3, 1, 1, 0.0, 0.0,
                                            GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                            new Insets(0, 0, 4, 4), 0, 0));

                                        //---- buttonDeleteUserLibrary ----
                                        buttonDeleteUserLibrary.setText(context.cfg.gs("Navigator.buttonDeleteUserLibrary.text"));
                                        buttonDeleteUserLibrary.setToolTipText(context.cfg.gs("Navigator.buttonDeleteUserLibrary.toolTipText"));
                                        panelUserOptions.add(buttonDeleteUserLibrary, new GridBagConstraints(6, 3, 1, 1, 0.0, 0.0,
                                            GridBagConstraints.WEST, GridBagConstraints.VERTICAL,
                                            new Insets(0, 0, 4, 4), 0, 0));

                                        //---- buttonUpdateUserLibrary ----
                                        buttonUpdateUserLibrary.setText(context.cfg.gs("Navigator.buttonUpdateUserLibrary.text"));
                                        buttonUpdateUserLibrary.setToolTipText(context.cfg.gs("Navigator.buttonUpdateUserLibrary.toolTipText"));
                                        panelUserOptions.add(buttonUpdateUserLibrary, new GridBagConstraints(8, 3, 1, 1, 0.0, 0.0,
                                            GridBagConstraints.WEST, GridBagConstraints.VERTICAL,
                                            new Insets(0, 0, 4, 0), 0, 0));

                                        //---- labelGrants ----
                                        labelGrants.setText(context.cfg.gs("Navigator.labelGrants.text"));
                                        panelUserOptions.add(labelGrants, new GridBagConstraints(1, 4, 1, 1, 0.0, 0.0,
                                            GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                            new Insets(7, 0, 4, 4), 0, 0));

                                        //======== scrollPaneGrants ========
                                        {

                                            //---- tableGrants ----
                                            tableGrants.setAutoCreateRowSorter(true);
                                            tableGrants.setAutoResizeMode(JTable.AUTO_RESIZE_NEXT_COLUMN);
                                            tableGrants.setFillsViewportHeight(true);
                                            tableGrants.setRowSelectionAllowed(false);
                                            tableGrants.setShowVerticalLines(false);
                                            scrollPaneGrants.setViewportView(tableGrants);
                                        }
                                        panelUserOptions.add(scrollPaneGrants, new GridBagConstraints(2, 4, 7, 8, 0.5, 0.5,
                                            GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                                            new Insets(0, 0, 0, 0), 0, 0));
                                    }
                                    userTab.add(panelUserOptions, BorderLayout.CENTER);

                                    //======== panelUserBottom ========
                                    {
                                        panelUserBottom.setLayout(new BorderLayout());

                                        //---- labelUserCounts ----
                                        labelUserCounts.setText(context.cfg.gs("Navigator.labelUserCounts.text"));
                                        labelUserCounts.setHorizontalAlignment(SwingConstants.CENTER);
                                        panelUserBottom.add(labelUserCounts, BorderLayout.CENTER);

                                        //======== panelUsertButtons ========
                                        {
                                            panelUsertButtons.setLayout(new FlowLayout(FlowLayout.RIGHT, 4, 4));

                                            //---- buttonReadAll ----
                                            buttonReadAll.setText(context.cfg.gs("Navigator.buttonReadAll.text"));
                                            buttonReadAll.setMnemonic(context.cfg.gs("Navigator.buttonReadAll.mnemonic").charAt(0));
                                            panelUsertButtons.add(buttonReadAll);

                                            //---- buttonWriteAll ----
                                            buttonWriteAll.setText(context.cfg.gs("Navigator.buttonWriteAll.text"));
                                            buttonWriteAll.setMnemonic(context.cfg.gs("Navigator.buttonWriteAll.mnemonic").charAt(0));
                                            panelUsertButtons.add(buttonWriteAll);

                                            //---- hSpacer12 ----
                                            hSpacer12.setPreferredSize(new Dimension(8, 10));
                                            hSpacer12.setMinimumSize(new Dimension(8, 12));
                                            panelUsertButtons.add(hSpacer12);
                                        }
                                        panelUserBottom.add(panelUsertButtons, BorderLayout.EAST);
                                    }
                                    userTab.add(panelUserBottom, BorderLayout.PAGE_END);
                                }
                                tabbedPaneLibrarySpaces.addTab(context.cfg.gs("LibrariesUI.user"), userTab);
                                tabbedPaneLibrarySpaces.setMnemonicAt(3, context.cfg.gs("Navigator.userTab.tab.mnemonic").charAt(0));
                            }
                            panelOptions.add(tabbedPaneLibrarySpaces, BorderLayout.CENTER);
                        }
                        splitPaneLibs.setRightComponent(panelOptions);
                    }
                    panelLibraries.add(splitPaneLibs, BorderLayout.CENTER);

                    //======== buttonBarLibs ========
                    {
                        buttonBarLibs.setBorder(new EmptyBorder(12, 0, 0, 0));
                        buttonBarLibs.setPreferredSize(new Dimension(256, 42));
                        buttonBarLibs.setMinimumSize(new Dimension(256, 42));
                        buttonBarLibs.setMaximumSize(new Dimension(2147483647, 42));
                        buttonBarLibs.setLayout(new GridBagLayout());
                        ((GridBagLayout)buttonBarLibs.getLayout()).columnWidths = new int[] {80, 80};

                        //---- saveButton ----
                        saveButton.setText(context.cfg.gs("Z.ok"));
                        saveButton.setToolTipText(context.cfg.gs("Libraries.save.toolTip.text"));
                        saveButton.setMnemonic(context.cfg.gs("Navigator.saveButton.mnemonic_2").charAt(0));
                        buttonBarLibs.add(saveButton, new GridBagConstraints(0, 0, 1, 1, 0.0, 0.0,
                            GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                            new Insets(0, 0, 0, 0), 0, 0));

                        //---- cancelButton ----
                        cancelButton.setText(context.cfg.gs("Libraries.undo"));
                        cancelButton.setToolTipText(context.cfg.gs("Libraries.cancel.toolTip.text"));
                        cancelButton.setMnemonic(context.cfg.gs("Navigator.cancelButton.mnemonic").charAt(0));
                        buttonBarLibs.add(cancelButton, new GridBagConstraints(1, 0, 1, 1, 0.0, 0.0,
                            GridBagConstraints.CENTER, GridBagConstraints.BOTH,
                            new Insets(0, 0, 0, 0), 0, 0));
                    }
                    panelLibraries.add(buttonBarLibs, BorderLayout.SOUTH);
                }
                tabbedPaneMain.addTab(context.cfg.gs("Navigator.splitPane.Libraries.tab.title"), panelLibraries);
                tabbedPaneMain.setMnemonicAt(1, context.cfg.gs("Navigator.splitPane.Libraries.tab.mnemonic").charAt(0));
            }
            panelMain.add(tabbedPaneMain);

            //---- vSpacer7 ----
            vSpacer7.setPreferredSize(new Dimension(2, 1));
            vSpacer7.setMinimumSize(new Dimension(2, 1));
            vSpacer7.setMaximumSize(new Dimension(2, 1));
            panelMain.add(vSpacer7);
        }
        contentPane.add(panelMain, BorderLayout.CENTER);

        //---- hSpacer8 ----
        hSpacer8.setPreferredSize(new Dimension(2, 10));
        hSpacer8.setMinimumSize(new Dimension(2, 12));
        hSpacer8.setMaximumSize(new Dimension(2, 32767));
        contentPane.add(hSpacer8, BorderLayout.WEST);

        //---- hSpacer9 ----
        hSpacer9.setPreferredSize(new Dimension(2, 10));
        hSpacer9.setMinimumSize(new Dimension(2, 12));
        hSpacer9.setMaximumSize(new Dimension(2, 32767));
        contentPane.add(hSpacer9, BorderLayout.EAST);

        //======== panelStatus ========
        {
            panelStatus.setPreferredSize(new Dimension(72, 22));
            panelStatus.setMinimumSize(new Dimension(72, 22));
            panelStatus.setMaximumSize(new Dimension(72, 22));
            panelStatus.setLayout(new GridBagLayout());

            //---- labelStatusLeft ----
            labelStatusLeft.setHorizontalAlignment(SwingConstants.LEFT);
            labelStatusLeft.setIconTextGap(0);
            panelStatus.add(labelStatusLeft, new GridBagConstraints(0, 0, 1, 1, 1.0, 0.0,
                GridBagConstraints.WEST, GridBagConstraints.VERTICAL,
                new Insets(0, 10, 0, 4), 0, 0));

            //---- labelStatusMiddle ----
            labelStatusMiddle.setHorizontalAlignment(SwingConstants.CENTER);
            labelStatusMiddle.setHorizontalTextPosition(SwingConstants.CENTER);
            labelStatusMiddle.setIconTextGap(0);
            panelStatus.add(labelStatusMiddle, new GridBagConstraints(1, 0, 1, 1, 1.0, 0.0,
                GridBagConstraints.CENTER, GridBagConstraints.VERTICAL,
                new Insets(0, 0, 0, 4), 0, 0));

            //---- labelStatusRight ----
            labelStatusRight.setHorizontalAlignment(SwingConstants.RIGHT);
            labelStatusRight.setIconTextGap(0);
            panelStatus.add(labelStatusRight, new GridBagConstraints(2, 0, 1, 1, 1.0, 0.0,
                GridBagConstraints.EAST, GridBagConstraints.VERTICAL,
                new Insets(0, 0, 0, 14), 0, 0));
        }
        contentPane.add(panelStatus, BorderLayout.SOUTH);
        pack();
        setLocationRelativeTo(getOwner());

        //======== popupMenuBrowser ========
        {
            popupMenuBrowser.setPreferredSize(new Dimension(212, 194));

            //---- popupMenuItemRefresh ----
            popupMenuItemRefresh.setText(context.cfg.gs("Navigator.popupMenuItemRefresh.text"));
            popupMenuItemRefresh.setMnemonic(context.cfg.gs("Navigator.popupMenuItemRefresh.mnemonic").charAt(0));
            popupMenuItemRefresh.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0));
            popupMenuItemRefresh.setIcon(new ImageIcon(getClass().getResource("/refresh.png")));
            popupMenuBrowser.add(popupMenuItemRefresh);
            popupMenuBrowser.addSeparator();

            //---- popupMenuItemCopy ----
            popupMenuItemCopy.setText(context.cfg.gs("Navigator.popupMenu.Copy.text"));
            popupMenuItemCopy.setMnemonic(context.cfg.gs("Navigator.popupMenu.Copy.mnemonic").charAt(0));
            popupMenuItemCopy.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_C, KeyEvent.CTRL_DOWN_MASK));
            popupMenuItemCopy.setIcon(new ImageIcon(getClass().getResource("/copy.png")));
            popupMenuBrowser.add(popupMenuItemCopy);

            //---- popupMenuItemCut ----
            popupMenuItemCut.setText(context.cfg.gs("Navigator.popupMenu.Cut.text"));
            popupMenuItemCut.setMnemonic(context.cfg.gs("Navigator.popupMenu.Cut.mnemonic").charAt(0));
            popupMenuItemCut.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_X, KeyEvent.CTRL_DOWN_MASK));
            popupMenuItemCut.setIcon(new ImageIcon(getClass().getResource("/cut.png")));
            popupMenuBrowser.add(popupMenuItemCut);

            //---- popupMenuItemPaste ----
            popupMenuItemPaste.setText(context.cfg.gs("Navigator.popupMenu.Paste.text"));
            popupMenuItemPaste.setMnemonic(context.cfg.gs("Navigator.popupMenu.Paste.mnemonic").charAt(0));
            popupMenuItemPaste.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_V, KeyEvent.CTRL_DOWN_MASK));
            popupMenuItemPaste.setIcon(new ImageIcon(getClass().getResource("/paste.png")));
            popupMenuBrowser.add(popupMenuItemPaste);
            popupMenuBrowser.addSeparator();

            //---- popupMenuItemDelete ----
            popupMenuItemDelete.setText(context.cfg.gs("Navigator.popupMenu.Delete.text"));
            popupMenuItemDelete.setMnemonic(context.cfg.gs("Navigator.popupMenu.Delete.mnemonic").charAt(0));
            popupMenuItemDelete.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0));
            popupMenuItemDelete.setIcon(new ImageIcon(getClass().getResource("/delete-x.png")));
            popupMenuBrowser.add(popupMenuItemDelete);
            popupMenuBrowser.addSeparator();

            //---- popupMenuItemNewFolder ----
            popupMenuItemNewFolder.setText(context.cfg.gs("Navigator.popupMenu.NewFolder.text"));
            popupMenuItemNewFolder.setMnemonic(context.cfg.gs("Navigator.popupMenu.NewFolder.mnemonic").charAt(0));
            popupMenuItemNewFolder.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F7, 0));
            popupMenuItemNewFolder.setIcon(new ImageIcon(getClass().getResource("/new-folder.png")));
            popupMenuBrowser.add(popupMenuItemNewFolder);

            //---- popupMenuItemRename ----
            popupMenuItemRename.setText(context.cfg.gs("Navigator.popupMenu.Rename.text"));
            popupMenuItemRename.setMnemonic(context.cfg.gs("Navigator.popupMenu.Rename.mnemonic").charAt(0));
            popupMenuItemRename.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F2, 0));
            popupMenuItemRename.setIcon(new ImageIcon(getClass().getResource("/rename.png")));
            popupMenuBrowser.add(popupMenuItemRename);

            //---- popupMenuItemTouch ----
            popupMenuItemTouch.setText(context.cfg.gs("Navigator.popupMenu.Touch.text"));
            popupMenuItemTouch.setMnemonic(context.cfg.gs("Navigator.popupMenu.Touch.mnemonic").charAt(0));
            popupMenuItemTouch.setIcon(new ImageIcon(getClass().getResource("/touch.png")));
            popupMenuItemTouch.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_T, KeyEvent.CTRL_DOWN_MASK));
            popupMenuBrowser.add(popupMenuItemTouch);
        }

        //======== popupMenuLog ========
        {
            popupMenuLog.setPreferredSize(new Dimension(188, 156));

            //---- popupMenuItemFindNext ----
            popupMenuItemFindNext.setText(context.cfg.gs("Navigator.popupMenuItemFindNext.text"));
            popupMenuItemFindNext.setMnemonic(context.cfg.gs("Navigator.popupMenuItemFindNext.mnemonic").charAt(0));
            popupMenuItemFindNext.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F3, 0));
            popupMenuItemFindNext.setIcon(new ImageIcon(getClass().getResource("/find-next.png")));
            popupMenuLog.add(popupMenuItemFindNext);

            //---- popupMenuItemFind ----
            popupMenuItemFind.setText(context.cfg.gs("Navigator.popupMenuItemFind.text"));
            popupMenuItemFind.setMnemonic(context.cfg.gs("Navigator.popupMenuItemFind.mnemonic").charAt(0));
            popupMenuItemFind.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_F, KeyEvent.CTRL_DOWN_MASK));
            popupMenuItemFind.setIcon(new ImageIcon(getClass().getResource("/find.png")));
            popupMenuLog.add(popupMenuItemFind);
            popupMenuLog.addSeparator();

            //---- popupMenuItemTop ----
            popupMenuItemTop.setText(context.cfg.gs("Navigator.popupMenuItemTop.text"));
            popupMenuItemTop.setMnemonic(context.cfg.gs("Navigator.popupMenuItemTop.mnemonic").charAt(0));
            popupMenuItemTop.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_HOME, KeyEvent.CTRL_DOWN_MASK));
            popupMenuItemTop.setIcon(new ImageIcon(getClass().getResource("/top.png")));
            popupMenuLog.add(popupMenuItemTop);

            //---- popupMenuItemBottom ----
            popupMenuItemBottom.setText(context.cfg.gs("Navigator.popupMenu.Bottom.text"));
            popupMenuItemBottom.setMnemonic(context.cfg.gs("Navigator.popupMenu.Bottom.mnemonic").charAt(0));
            popupMenuItemBottom.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_END, KeyEvent.CTRL_DOWN_MASK));
            popupMenuItemBottom.setIcon(new ImageIcon(getClass().getResource("/bottom.png")));
            popupMenuLog.add(popupMenuItemBottom);
            popupMenuLog.addSeparator();

            //---- popupMenuItemClear ----
            popupMenuItemClear.setText(context.cfg.gs("Navigator.popupMenu.Clear.text"));
            popupMenuItemClear.setMnemonic(context.cfg.gs("Navigator.popupMenu.Clear.mnemonic").charAt(0));
            popupMenuItemClear.setIcon(new ImageIcon(getClass().getResource("/clear.png")));
            popupMenuLog.add(popupMenuItemClear);
            popupMenuLog.addSeparator();

            //---- popupCheckBoxMenuItemWordWrap ----
            popupCheckBoxMenuItemWordWrap.setText(context.cfg.gs("Navigator.popupCheckBoxMenuItemWordWrap.text"));
            popupCheckBoxMenuItemWordWrap.setMnemonic(context.cfg.gs("Navigator.popupCheckBoxMenuItemWordWrap.mnemonic").charAt(0));
            popupCheckBoxMenuItemWordWrap.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_R, KeyEvent.CTRL_DOWN_MASK));
            popupMenuLog.add(popupCheckBoxMenuItemWordWrap);
        }
        // JFormDesigner - End of component initialization  //GEN-END:initComponents
    }

    // JFormDesigner - Variables declaration - DO NOT MODIFY  //GEN-BEGIN:variables
    public JMenuBar menuBarMain;
    public JMenu menuFile;
    public JMenuItem menuItemOpenPublisher;
    public JMenuItem menuItemOpenSubscriber;
    public JMenuItem menuItemOpenHintKeys;
    public JMenuItem menuItemOpenHintTracking;
    public JMenu menuItemClose;
    public JMenuItem menuItemClosePublisher;
    public JMenuItem menuItemCloseSubscriber;
    public JMenuItem menuItemCloseHintKeys;
    public JMenuItem menuItemCloseHintTracking;
    public JMenuItem menuItemGenerate;
    public JMenuItem menuItemSaveLayout;
    public JMenuItem menuItemQuitTerminate;
    public JMenuItem menuItemFileQuit;
    public JMenu menuEdit;
    public JMenuItem menuItemCopy;
    public JMenuItem menuItemCut;
    public JMenuItem menuItemPaste;
    public JMenuItem menuItemDelete;
    public JMenuItem menuItemNewFolder;
    public JMenuItem menuItemRename;
    public JMenuItem menuItemTouch;
    public JMenuItem menuItemFind;
    public JMenuItem menuItemFindNext;
    public JMenu menuView;
    public JMenuItem menuItemProgress;
    public JMenuItem menuItemRefresh;
    public JCheckBoxMenuItem radioButtonAutoRefresh;
    public JCheckBoxMenuItem menuItemShowHidden;
    public JCheckBoxMenuItem menuItemShowNavigation;
    public JCheckBoxMenuItem menuItemShowToolbar;
    public JCheckBoxMenuItem menuItemWordWrap;
    public JMenu menuBookmarks;
    public JMenuItem menuItemAddBookmark;
    public JMenuItem menuItemBookmarksDelete;
    public JMenu menuTools;
    public JMenuItem menuItemDuplicates;
    public JMenuItem menuItemEmptyFinder;
    public JMenuItem menuItemArchiver;
    public JMenuItem menuItemCleanup;
    public JMenuItem menuItemJunk;
    public JMenuItem menuItemOperations;
    public JMenuItem menuItemRenamer;
    public JMenuItem menuItemSleep;
    public JMenuItem menuItemExternalTools;
    public JMenuItem menuItemPlexGenerator;
    public JMenu menuJobs;
    public JMenuItem menuItemJobsManage;
    public JMenu menuSystem;
    public JMenuItem menuItemHints;
    public JMenuItem menuItemBlacklist;
    public JMenuItem menuItemWhitelist;
    public JMenuItem menuItemAuthKeys;
    public JMenuItem menuItemHintKeys;
    public JMenuItem menuItemEmail;
    public JMenuItem menuItemTemplates;
    public JMenuItem menuItemSettings;
    public JMenu menuWindows;
    public JMenuItem menuItemMaximize;
    public JMenuItem menuItemMinimize;
    public JMenuItem menuItemRestore;
    public JMenuItem menuItemResetDialogs;
    public JMenuItem menuItemSplitHorizontal;
    public JMenuItem menuItemSplitVertical;
    public JMenu menuHelp;
    public JMenuItem menuItemControls;
    public JMenuItem menuItemGettingStarted;
    public JMenuItem menuItemWebSite;
    public JMenuItem menuItemDiscussions;
    public JMenuItem menuItemDocumentation;
    public JMenuItem menuItemGitHubProject;
    public JMenuItem menuItemIssue;
    public JMenuItem menuItemChangelist;
    public JMenuItem menuItemReleaseNotes;
    public JMenuItem menuItemUpdates;
    public JMenuItem menuItemAbout;
    public JPanel panelAlertsMenu;
    public JLabel labelAlertBlankMenu;
    public JLabel labelAlertHintsMenu;
    public JLabel labelAlertUpdateMenu;
    public JButton buttonHintTrackingMenu;
    public JLabel labelUserMenu;
    public JPanel panelMain;
    public JPanel panelToolbar;
    public JMenuBar menuToolbar;
    public JButton menuTbCopy;
    public JButton menuTbCut;
    public JButton menuTbPaste;
    public JButton menuTbDelete;
    public JButton menuTbNewFolder;
    public JButton menuTbRefresh;
    public JPanel panelAlertsToolbar;
    public JLabel labelAlertBlankToolbar;
    public JLabel labelAlertHintsToolbar;
    public JLabel labelAlertUpdateToolbar;
    public JButton buttonHintTrackingToolbar;
    public JLabel labelUserToolbar;
    public JPanel vSpacer5;
    public JTabbedPane tabbedPaneMain;
    public JSplitPane splitPaneBrowser;
    public JPanel panelBrowserTop;
    public JPanel panelLocationAndButtons;
    public JPanel panelLocationAndTracker;
    public JPanel vSpacer1;
    public JPanel panelLocation;
    public JPanel panelLocationLeft;
    public JButton buttonBack;
    public JButton buttonForward;
    public JButton buttonUp;
    public JTextField textFieldLocation;
    public JPanel hSpacer1;
    public JPanel panelHintTracking;
    public JButton buttonHintTracking;
    public JPanel hSpacer2;
    public JPanel vSpacer2;
    public JSplitPane splitPaneTwoBrowsers;
    public JTabbedPane tabbedPaneBrowserOne;
    public JPanel panelCollectionOne;
    public JSplitPane splitPaneCollectionOne;
    public JScrollPane scrollPaneTreeCollectionOne;
    public JTree treeCollectionOne;
    public JScrollPane scrollPaneTableCollectionOne;
    public JTable tableCollectionOne;
    public JPanel panelSystemOne;
    public JSplitPane splitPaneSystemOne;
    public JScrollPane scrollPaneTreeSystemOne;
    public JTree treeSystemOne;
    public JScrollPane scrollPaneTableSystemOne;
    public JTable tableSystemOne;
    public JTabbedPane tabbedPaneBrowserTwo;
    public JPanel panelCollectionTwo;
    public JSplitPane splitPaneCollectionTwo;
    public JScrollPane scrollPaneTreeCollectionTwo;
    public JTree treeCollectionTwo;
    public JScrollPane scrollPaneTableCollectionTwo;
    public JTable tableCollectionTwo;
    public JPanel panelSystemTwo;
    public JSplitPane splitPaneSystemTwo;
    public JScrollPane scrollPaneTreeSystemTwo;
    public JTree treeSystemTwo;
    public JScrollPane scrollPaneTableSystemTwo;
    public JTable tableSystemTwo;
    public JTabbedPane tabbedPaneNavigatorBottom;
    public JScrollPane scrollPaneLog;
    public JTextArea textAreaLog;
    public JScrollPane scrollPaneProperties;
    public JEditorPane textAreaProperties;
    public JPanel panelLibraries;
    public JPanel panelLibsTop;
    public JPanel panelTopButtons;
    public JPanel hSpacer7;
    public JButton buttonNew;
    public JButton buttonCopy;
    public JButton buttonDelete;
    public JPanel hSpacer10;
    public JLabel dynamicLabel;
    public JPanel panelHelp;
    public JLabel labelLibrariesHelp;
    public JSplitPane splitPaneLibs;
    public JScrollPane scrollPaneConfig;
    public JTable librariesConfigItems;
    public JPanel panelOptions;
    public JPanel panelControls;
    public JPanel topType;
    public JPanel vSpacer0;
    public JPanel panelLibraryType;
    public JPanel hSpacer3;
    public JLabel labelLibaryType;
    public JPanel panelCardBox;
    public JPanel vSpacer3;
    public JSeparator separator13;
    public JPanel vSpacer4;
    public JTabbedPane tabbedPaneLibrarySpaces;
    public JScrollPane scrollPaneGeneral;
    public JPanel generalOptions;
    public JPanel panelGettingStartedCard;
    public JLabel labelOperationGettingStarted;
    public JPanel panelLibraryCard;
    public JPanel hSpacer4;
    public JPanel hSpacer6;
    public JPanel vSpacer6;
    public JPanel hSpacer5;
    public JLabel label1;
    public JTextField textFieldPath;
    public JLabel labelKey;
    public JTextField textFieldKey;
    public JPanel vSpacer33;
    public JButton buttonLibraryGenerateKey;
    public JLabel labelHost;
    public JTextField textFieldHost;
    public JPanel vSpacer34;
    public JLabel labelListen;
    public JTextField textFieldListen;
    public JPanel vSpacer35;
    public JLabel labelTimeout;
    public JTextField textFieldTimeout;
    public JPanel vSpacer36;
    public JLabel labelFlavor;
    public JComboBox<String> comboBoxFlavor;
    public JPanel vSpacer37;
    public JLabel labelCase;
    public JCheckBox checkBoxCase;
    public JPanel vSpacer38;
    public JLabel labelTempDated;
    public JCheckBox checkBoxTempDated;
    public JPanel vSpacer42;
    public JLabel labelTempLocation;
    public JTextField textFieldTempLocation;
    public JPanel vSpacer39;
    public JButton buttonLibrarySelectTempLocation;
    public JLabel labelTerminalAllosed;
    public JCheckBox checkBoxTerminalAllowed;
    public JPanel vSpacer40;
    public JLabel labelIgnores;
    public JPanel panelLibrariesIgnorePatternsBox;
    public JScrollPane scrollPaneLibrariesIgnorePatterns;
    public JList<String> listLibrariesIgnorePatterns;
    public JPanel panelLibrariesIgnorePatternsButtons;
    public JButton buttonLibrariesAddIgnore;
    public JButton buttonLibrariesRemoveIgnore;
    public JPanel vSpacer41;
    public JLabel labelEmailAddr;
    public JTextField textFieldEmailAddr;
    public JPanel vSpacer44;
    public JLabel labelMismatches;
    public JCheckBox checkBoxMismatches;
    public JLabel labelFormat;
    public JComboBox<String> comboBoxFormat;
    public JPanel vSpacer43;
    public JLabel labelWhatsNew;
    public JCheckBox checkBoxWhatsNew;
    public JLabel labelSkipOffline;
    public JCheckBox checkBoxSkipOffline;
    public JPanel panelXCard;
    public JPanel panelYCard;
    public JPanel locationsTab;
    public JScrollPane scrollPaneLocations;
    public JTable tableLocations;
    public JPanel panelLocButtons;
    public JButton buttonAddLocation;
    public JButton buttonRemoveLocation;
    public JPanel bibliographyTab;
    public JSplitPane splitPanelBiblio;
    public JPanel panelBiblioLibraries;
    public JPanel panelHeader;
    public JLabel labelLibraries;
    public JLabel labelMatchDates;
    public JScrollPane scrollPaneBiblioLibraries;
    public JTable tableBiblioLibraries;
    public JPanel panelSources;
    public JPanel panelSourcesTop;
    public JLabel labelSpacer42;
    public JLabel labelSources;
    public JScrollPane scrollPaneSources;
    public JList listSources;
    public JPanel panelSourceButtons;
    public JButton buttonAddSource;
    public JButton buttonAddMultiSource;
    public JButton buttonUpSource;
    public JButton buttonDownSource;
    public JButton buttonRemoveSource;
    public JPanel panelBiblioButtons;
    public JButton buttonAddLibrary;
    public JButton buttonRemoveLibrary;
    public JPanel userTab;
    public JPanel panelUserOptions;
    public JPanel hSpacer11;
    public JPanel hSpacer13;
    public JLabel labelUserName;
    public JTextField textFieldUserName;
    public JButton buttonInviteUser;
    public JLabel labelUserType;
    public JComboBox comboBoxUserType;
    public JLabel labelUserLibraries;
    public JComboBox comboBoxLibraries;
    public JButton buttonAddUserLibrary;
    public JButton buttonDeleteUserLibrary;
    public JButton buttonUpdateUserLibrary;
    public JLabel labelGrants;
    public JScrollPane scrollPaneGrants;
    public JTable tableGrants;
    public JPanel panelUserBottom;
    public JLabel labelUserCounts;
    public JPanel panelUsertButtons;
    public JButton buttonReadAll;
    public JButton buttonWriteAll;
    public JPanel hSpacer12;
    public JPanel buttonBarLibs;
    public JButton saveButton;
    public JButton cancelButton;
    public JPanel vSpacer7;
    public JPanel hSpacer8;
    public JPanel hSpacer9;
    public JPanel panelStatus;
    public JLabel labelStatusLeft;
    public JLabel labelStatusMiddle;
    public JLabel labelStatusRight;
    public JPopupMenu popupMenuBrowser;
    public JMenuItem popupMenuItemRefresh;
    public JMenuItem popupMenuItemCopy;
    public JMenuItem popupMenuItemCut;
    public JMenuItem popupMenuItemPaste;
    public JMenuItem popupMenuItemDelete;
    public JMenuItem popupMenuItemNewFolder;
    public JMenuItem popupMenuItemRename;
    public JMenuItem popupMenuItemTouch;
    public JPopupMenu popupMenuLog;
    public JMenuItem popupMenuItemFindNext;
    public JMenuItem popupMenuItemFind;
    public JMenuItem popupMenuItemTop;
    public JMenuItem popupMenuItemBottom;
    public JMenuItem popupMenuItemClear;
    public JCheckBoxMenuItem popupCheckBoxMenuItemWordWrap;
    // JFormDesigner - End of variables declaration  //GEN-END:variables
    //
    // @formatter:on
    // </editor-fold>

}
