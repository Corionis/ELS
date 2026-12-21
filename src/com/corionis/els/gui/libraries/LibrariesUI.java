package com.corionis.els.gui.libraries;

import com.corionis.els.Context;
import com.corionis.els.Utils;
import com.corionis.els.gui.MainFrame;
import com.corionis.els.gui.NavHelp;
import com.corionis.els.MungeException;
import com.corionis.els.gui.browser.NavTreeUserObject;
import com.corionis.els.gui.jobs.Conflict;
import com.corionis.els.gui.util.*;
import com.corionis.els.jobs.*;
import com.corionis.els.repository.*;
import com.corionis.els.tools.AbstractTool;

import javax.swing.*;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.filechooser.FileFilter;
import javax.swing.table.TableColumn;
import javax.swing.text.PlainDocument;
import java.awt.*;
import java.awt.event.*;
import java.io.File;
import java.text.MessageFormat;
import java.util.*;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@SuppressWarnings(value = "unchecked")

/**
 * Libraries tab
 */
public class LibrariesUI
{
    public JTable configItems;
    protected ArrayList<LibMeta> deletedLibraries;
    private BiblioLibrariesTableModel biblioLibrariesTableModel;
    private JComboBox comboBoxMode;
    public ConfigModel configModel;
    private Context context;
    private int currentConfigIndex = -1;
    private LibraryMapping currentLibrary = null;
    private int currentLibraryIndex = 0;
    private int currentLocationIndex = 0;
    private int currentSourceIndex = -1;
    private DirectoryPicker directoryPicker = null;
    public String displayName;
    private boolean dontAsk = false;
    public GrantsTableModel grantsTableModel;
    private NavHelp helpDialog;
    private Jobs jobsHandler = null;
    private ArrayList<AbstractTool> jobsList;
    private File lastDirectory;
    private int lastTab = 0;
    private ArrayList<LibraryMapping> libraryMappings = null;
    private LibrarySelectorTableModel librarySelectorTableModel = null;
    private LibrarySelector[] librarySelectors = null;
    private DefaultListModel listSourcesModel = null;
    private boolean loading = false; // avoid unnecessary change events while loading data
    private LocationsTableModel locationsTableModel = null;
    private Logger logger = LogManager.getLogger("applog");
    private MainFrame mf;
    private Mode[] modes;
    private NumberFilter numberFilter;
    private boolean promptingKeyChange = false;
    private boolean readAll = false;
    private Repositories repositories = null;
    private boolean writeAll = false;

    public static enum Cards {Library, HintServer}

    private LibrariesUI()
    {
        // hide default constructor
    }

    public LibrariesUI(Context context)
    {
        this.context = context;
        this.mf = context.mainFrame;
        this.displayName = context.cfg.gs("Navigator.splitPane.Libraries.tab.title");
        initialize();
    }

    private void actionCopyClicked(ActionEvent e)
    {
        int index = configItems.getSelectedRow();
        if (index >= 0)
        {
            LibMeta original = (LibMeta) configModel.getValueAt(index, 0);
            String rename = original.description + context.cfg.gs("Z.copy");
            if (configModel.findMeta(rename, null) == null)
            {
                LibMeta copy = original.clone();
                copy.description = rename;
                copy.repo.getLibraryData().libraries.description = rename;
                copy.key = "";
                copy.repo.getLibraryData().libraries.key = "";
                copy.path = "";
                copy.repo.setJsonFilename("");
                copy.repo.setDynamic(false);
                copy.setDataHasChanged();
                configModel.addRow(new Object[]{copy});

                currentConfigIndex = configModel.getRowCount() - 1;
                int saveCci = currentConfigIndex;
                boolean saveDhc = original.isDataChanged();
                loadGeneralTab();
                original.setDataHasChanged(saveDhc);
                currentConfigIndex = saveCci;
                configItems.editCellAt(currentConfigIndex, 0);
                configItems.changeSelection(currentConfigIndex, 0, false, false);
                configItems.getEditorComponent().requestFocus();
                ((JTextField) configItems.getEditorComponent()).selectAll();
            }
            else
            {
                JOptionPane.showMessageDialog(mf, context.cfg.gs("Z.please.rename.the.existing") +
                        rename, displayName, JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    private void actionDeleteClicked(ActionEvent e)
    {
        int index = configItems.getSelectedRow();
        if (index >= 0)
        {
            if (mf.librariesConfigItems.isEditing())
                mf.librariesConfigItems.getCellEditor().stopCellEditing();

            LibMeta libMeta = (LibMeta) configModel.getValueAt(index, 0);
            int reply = JOptionPane.showConfirmDialog(mf, context.cfg.gs("Z.are.you.sure.you.want.to.delete.configuration") + libMeta.description,
                    context.cfg.gs("Z.delete.configuration"), JOptionPane.YES_NO_OPTION);
            if (reply == JOptionPane.YES_OPTION)
            {
                int answer = configModel.checkJobConflicts(libMeta.description, null, false);
                if (answer >= 0)
                {
                    // add to delete list if file exists
                    File file = new File(libMeta.path);
                    if (file.exists())
                    {
                        deletedLibraries.add(libMeta);
                    }
                    libMeta.setDataHasChanged();

                    configModel.removeRow(index);
                    if (index > configModel.getRowCount() - 1)
                        index = configModel.getRowCount() - 1;
                    if (index < 0)
                        index = 0;
                    currentConfigIndex = index;
                    configModel.fireTableDataChanged();
                    if (configModel.getRowCount() > 0)
                    {
                        loadGeneralTab();
                        configItems.changeSelection(index, 0, false, false);
                    }
                    else
                    {
                        mf.tabbedPaneLibrarySpaces.setSelectedIndex(0);
                        ((CardLayout) mf.generalOptions.getLayout()).show(mf.generalOptions, "cardGettingStarted");

                        mf.labelLibaryType.setText("");
                        mf.buttonCopy.setEnabled(false);
                        mf.buttonDelete.setEnabled(false);
                    }
                }
                configItems.requestFocus();
            }
        }
    }

    private void actionGenerateUUIDClicked(ActionEvent e)
    {
        currentConfigIndex = configItems.getSelectedRow();
        if (currentConfigIndex >= 0)
        {
            LibMeta libMeta = (LibMeta) configModel.getValueAt(currentConfigIndex, 0);
            if (libMeta.key != null && libMeta.key.length() > 0)
            {
                int reply;
                String description = context.cfg.gs("Libraries.generate.new.uuid.for") + libMeta.description;
                String blank = "<html><body><br/></body></html>";
                String message = context.cfg.gs("Libraries.this.will.overwrite.any.existing.uuid");
                String question = context.cfg.gs("Z.are.you.sure");
                Object[] params = {description, blank, message, question};
                Object[] opts = {context.cfg.gs("Z.yes"), context.cfg.gs("Z.no")};

                reply = JOptionPane.showOptionDialog(context.mainFrame,
                        params,
                        context.cfg.gs("Navigator.splitPane.Libraries.tab.title"), JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE,
                        null, opts, opts[1]);

                if (reply != JOptionPane.YES_OPTION)
                    return;
            }

            UUID uuid = java.util.UUID.randomUUID();
            mf.textFieldKey.setText(uuid.toString());
            mf.textFieldKey.postActionEvent();
        }
    }

    private void actionHelpClicked(MouseEvent e)
    {
        if (helpDialog == null)
        {
            helpDialog = new NavHelp(mf, context, context.cfg.gs("Libraries.help"), "libraries_" + context.preferences.getLocale() + ".html");
            if (!helpDialog.fault)
                helpDialog.buttonFocus();
        }
        else
        {
            helpDialog.setVisible(true);
            helpDialog.toFront();
            helpDialog.requestFocus();
            helpDialog.buttonFocus();
        }
    }

    private void actionIgnorePatternAdd(ActionEvent e)
    {
        currentConfigIndex = configItems.getSelectedRow();
        if (currentConfigIndex >= 0)
        {
            String line1 = context.cfg.gs("Libraries.add.ignore.1");
            String line2 = context.cfg.gs("Libraries.add.ignore.2");
            String line3 = context.cfg.gs("Libraries.add.ignore.3");
            String line4 = context.cfg.gs("Libraries.add.ignore.4");
            String blank = "<html><body><br/></body></html>";
            Object[] params = {line1, blank, line2, line3, blank, line4};
            String pattern = JOptionPane.showInputDialog(mf, params, displayName, JOptionPane.PLAIN_MESSAGE);
            if (pattern != null && pattern.length() > 0)
            {
                LibMeta libMeta = (LibMeta) configModel.getValueAt(currentConfigIndex, 0);
                int newSize = libMeta.repo.getLibraryData().libraries.ignore_patterns.length + 1;
                String[] expanded = new String[newSize];
                System.arraycopy(libMeta.repo.getLibraryData().libraries.ignore_patterns, 0, expanded,
                        0, libMeta.repo.getLibraryData().libraries.ignore_patterns.length);
                expanded[newSize - 1] = pattern;
                libMeta.repo.getLibraryData().libraries.ignore_patterns = expanded;
                libMeta.setDataHasChanged();
                configModel.fireTableRowsUpdated(currentConfigIndex, currentConfigIndex);
                loadGeneralTab();
                mf.listLibrariesIgnorePatterns.setSelectionInterval(newSize - 1, newSize - 1);
            }
        }
    }

    private void actionIgnorePatternRemove(ActionEvent e)
    {
        currentConfigIndex = configItems.getSelectedRow();
        if (currentConfigIndex >= 0)
        {
            LibMeta libMeta = (LibMeta) configModel.getValueAt(currentConfigIndex, 0);
            if (libMeta.repo.getLibraryData().libraries.ignore_patterns.length > 0)
            {
                int[] selected = mf.listLibrariesIgnorePatterns.getSelectedIndices();
                if (selected.length > 0)
                {
                    int reply = JOptionPane.showConfirmDialog(mf,
                            MessageFormat.format(context.cfg.gs("Libraries.are.you.sure.remove.ignores"), selected.length), displayName,
                            JOptionPane.YES_NO_OPTION);
                    if (reply == JOptionPane.YES_OPTION)
                    {
                        String[] ignores = libMeta.repo.getLibraryData().libraries.ignore_patterns;
                        ArrayList<String> contracted = new ArrayList<>();
                        for (int i = 0; i < ignores.length; ++i)
                        {
                            contracted.add(ignores[i]);
                        }
                        for (int i = selected.length - 1; i >= 0; --i)
                        {
                            contracted.remove(selected[i]);
                        }
                        ignores = new String[contracted.size()];
                        for (int i = 0; i < contracted.size(); ++i)
                        {
                            ignores[i] = contracted.get(i);
                        }
                        libMeta.repo.getLibraryData().libraries.ignore_patterns = ignores;
                        libMeta.setDataHasChanged();
                        configModel.fireTableRowsUpdated(currentConfigIndex, currentConfigIndex);
                        loadGeneralTab();
                    }
                }
            }
        }
    }

    private void actionInviteUserClicked(ActionEvent e)
    {
        if (currentConfigIndex >= 0 && currentConfigIndex < configModel.getRowCount())
        {
            boolean changes = false;
            if (context.publisherRepo != null)
            {
                for (int i = 0; i < configModel.getRowCount() - 1; ++i)
                {
                    if (((LibMeta) configModel.getValueAt(i, 0)).repo.getJsonFilename().equals(context.publisherRepo.getJsonFilename()) && ((LibMeta) configModel.getValueAt(i, 0)).dataHasChanged)
                    {
                        changes = true;
                        break;
                    }
                }
            }

            LibMeta libMeta = (LibMeta) configModel.getValueAt(configItems.getSelectedRow(), 0);
            if (libMeta.dataHasChanged)
            {
                changes = true;
            }

            if (changes)
            {
                JOptionPane.showConfirmDialog(context.mainFrame, "Please save changes", displayName, -1, 2);
                return;
            }

            try
            {
                InviteUI inviteUI = new InviteUI(context.mainFrame, context, libMeta);
                inviteUI.setVisible(true);
                inviteUI.toFront();
                inviteUI.requestFocus();
            }
            catch (MungeException me)
            {
            }
        }
    }

    private void actionLibraryAdd(ActionEvent evt)
    {
        if (currentConfigIndex >= 0 && currentConfigIndex < configModel.getRowCount())
        {
            LibMeta libMeta = (LibMeta) configModel.getValueAt(currentConfigIndex, 0);
            try
            {
                Library lib = libMeta.repo.getLibrary(context.cfg.gs("Z.untitled"));
                if (lib == null)
                {
                    lib = new Library();
                    lib.name = context.cfg.gs("Z.untitled");
                    lib.sources = new String[0];

                    Library[] biblio = libMeta.repo.getLibraryData().libraries.bibliography;
                    int arraySize = biblio.length + 1;
                    Library[] expanded = new Library[arraySize];
                    System.arraycopy(libMeta.repo.getLibraryData().libraries.bibliography, 0, expanded,
                            0, libMeta.repo.getLibraryData().libraries.bibliography.length);
                    expanded[arraySize - 1] = lib;
                    libMeta.repo.getLibraryData().libraries.bibliography = expanded;
                    libMeta.setDataHasChanged();
                    configModel.fireTableRowsUpdated(currentConfigIndex, currentConfigIndex);

                    biblioLibrariesTableModel.addRow(new Object[]{lib});
                    currentLibraryIndex = arraySize - 1;
                    currentSourceIndex = -1;
                    loadBibliographyTab();

                    mf.tableBiblioLibraries.editCellAt(currentLibraryIndex, 0);
                    mf.tableBiblioLibraries.changeSelection(currentLibraryIndex, 0, false, false);
                    mf.tableBiblioLibraries.getEditorComponent().requestFocus();
                    ((JTextField) mf.tableBiblioLibraries.getEditorComponent()).selectAll();
                }
                else
                {
                    JOptionPane.showMessageDialog(mf, context.cfg.gs("Z.please.rename.the.existing") +
                            context.cfg.gs("Z.untitled"), displayName, JOptionPane.WARNING_MESSAGE);
                }
            }
            catch (MungeException e)
            {
                // should never happen
            }
        }
    }

    private void actionLibraryRemove(ActionEvent e)
    {
        if (currentConfigIndex >= 0)
        {
            LibMeta libMeta = (LibMeta) configModel.getValueAt(currentConfigIndex, 0);
            int[] rows = mf.tableBiblioLibraries.getSelectedRows();
            if (rows.length > 0)
            {
                int row = rows[0];
                int reply = JOptionPane.showConfirmDialog(mf, java.text.MessageFormat.format(context.cfg.gs("Libraries.remove.library.from"),
                                libMeta.repo.getLibraryData().libraries.bibliography[row].name, libMeta.description),
                        displayName, JOptionPane.YES_NO_OPTION);
                if (reply == JOptionPane.YES_OPTION)
                {
                    Library[] libraries = libMeta.repo.getLibraryData().libraries.bibliography;
                    ArrayList<Library> libraryList = new ArrayList<>();
                    for (int i = 0; i < libraries.length; ++i)
                    {
                        libraryList.add(libraries[i]);
                    }
                    for (int i = rows.length - 1; i >= 0; --i)
                    {
                        libraryList.remove(rows[i]);
                    }
                    libraries = new Library[libraryList.size()];
                    for (int i = 0; i < libraryList.size(); ++i)
                    {
                        libraries[i] = libraryList.get(i);
                    }
                    libMeta.repo.getLibraryData().libraries.bibliography = libraries;

                    int index = -1;
                    libMeta.setDataHasChanged();
                    configModel.fireTableRowsUpdated(currentConfigIndex, currentConfigIndex);
                    if (index > libraryList.size())
                        index = libraryList.size() - 1;
                    if (index < 0)
                        index = 0;
                    currentLibraryIndex = index;
                    currentSourceIndex = -1;
                    if (libraries.length == 0)
                        biblioLibrariesTableModel.setRowCount(0);
                    else
                    {
                        mf.tableBiblioLibraries.changeSelection(currentLocationIndex, 0, false, false);
                        loadBibliographyTab();
                    }
                }
            }
        }
    }

    private void actionLocationAddClicked(ActionEvent e)
    {
        if (currentConfigIndex >= 0 && currentConfigIndex < configModel.getRowCount())
        {
            LibMeta libMeta = (LibMeta) configModel.getValueAt(currentConfigIndex, 0);

            directoryPicker = new DirectoryPicker(context,
                    context.cfg.gs("Libraries.select.new.location.path"),
                    context.cfg.gs("Libraries.select.new.location") + ": " + libMeta.repo.getLibraryData().libraries.description,
                    true, false, "");

            directoryPicker.browserSelectionButton.addActionListener(new ActionListener()
            {
                @Override
                public void actionPerformed(ActionEvent actionEvent)
                {
                    boolean done = false;
                    boolean empty = false;
                    boolean isSubscriber = false;
                    int reply = JOptionPane.NO_OPTION;
                    if (context.browser.lastComponent != null)
                    {
                        try
                        {
                            // get Browser selection(s)
                            ArrayList<Origin> origins = new ArrayList<Origin>();
                            isSubscriber = Origins.makeOriginsFromSelected(context, context.mainFrame, origins);

                            // anything selected in Browser?
                            if (origins != null && origins.size() > 0)
                            {
                                // there can be only one
                                int count = origins.size();
                                Origin origin = origins.get(0);
                                if (count != 1 || origin.getType() != NavTreeUserObject.REAL || !origin.tuo.isDir)
                                {
                                    JOptionPane.showMessageDialog(directoryPicker.pane,
                                            context.cfg.gs("Libraries.please.select.a.single.directory.to.add"),
                                            context.cfg.gs("Libraries.select.new.location.path"), JOptionPane.ERROR_MESSAGE);
                                }
                                else
                                {
                                    // make path relative if possible
                                    String path;
                                    if (origin.tuo.isRemote)
                                        path = origin.getLocation();
                                    else
                                        path = Utils.makeRelativePath(context.cfg.getWorkingDirectory(), origin.getLocation());

                                    // avoid duplicates
                                    boolean found = false;
                                    Location[] locations = libMeta.repo.getLibraryData().libraries.locations;
                                    for (int j = 0; j < locations.length; ++j)
                                    {
                                        if (locations[j].location.equals(path))
                                        {
                                            found = true;
                                            break;
                                        }
                                    }
                                    if (found)
                                    {
                                        JOptionPane.showMessageDialog(directoryPicker.pane,
                                                context.cfg.gs("Libraries.that.location.is.already.defined"),
                                                context.cfg.gs("Libraries.select.new.location.path"), JOptionPane.ERROR_MESSAGE);
                                        directoryPicker.directoryPathTextField.setText("");
                                        directoryPicker.pane.requestFocus();
                                    }
                                    else
                                    {
                                        // do origin repository and Libraries repository match?
                                        String key = origin.tuo.node.getMyRepo().getLibraryData().libraries.key;
                                        if (!libMeta.repo.getLibraryData().libraries.key.equals(key))
                                        {
                                            String name = libMeta.repo.getLibraryData().libraries.description;
                                            reply = JOptionPane.showConfirmDialog(directoryPicker.pane,
                                                    java.text.MessageFormat.format(context.cfg.gs("Libraries.selected.path.is.not.from.repository.continue"), name),
                                                    context.cfg.gs("Libraries.select.new.location.path"), JOptionPane.YES_NO_OPTION);
                                            //if (reply == JOptionPane.YES_OPTION)
                                                done = true;
                                        }
                                        else
                                        {
                                            // confirm using Browser selection
                                            directoryPicker.pane.requestFocus();
                                            String which = (isSubscriber) ? context.cfg.gs("Z.subscriber") : context.cfg.gs("Z.publisher");
                                            String message = MessageFormat.format(context.cfg.gs("Libraries.use.selected.item"), which);
                                            reply = JOptionPane.showConfirmDialog(directoryPicker.pane, message,
                                                    context.cfg.gs("Libraries.select.new.location.path"), JOptionPane.YES_NO_OPTION);
                                            done = true;
                                        }
                                    }

                                    if (reply == JOptionPane.YES_OPTION)
                                        directoryPicker.directoryPathTextField.setText(path);
                                }
                            }
                            else
                                empty = true;
                        }
                        catch (Exception e)
                        {
                            String msg = context.cfg.gs("Z.exception") + " " + Utils.getStackTrace(e);
                            if (e.getMessage() == null || !e.getMessage().equals("HANDLED_INTERNALLY"))
                            {
                                if (context.navigator != null)
                                {
                                    logger.error(msg);
                                    JOptionPane.showMessageDialog(directoryPicker.pane, msg,
                                            context.cfg.gs("Libraries.select.new.location.path"), JOptionPane.ERROR_MESSAGE);
                                }
                                else
                                    logger.error(msg);
                            }
                            else
                                logger.error(msg);
                        }
                    }
                    else
                        empty = true;

                    if (empty)
                    {
                        JOptionPane.showMessageDialog(directoryPicker.pane, context.cfg.gs("Libraries.nothing.selected.in.browser"),
                                context.cfg.gs("Libraries.select.new.location.path"), JOptionPane.WARNING_MESSAGE);
                    }
                }
            });

            directoryPicker.directorySelectionButton.addActionListener(new ActionListener()
            {
                @Override
                public void actionPerformed(ActionEvent actionEvent)
                {
                    String path = directorySystemPicker(context.cfg.gs("Libraries.select.new.location.path"));
                    path = Utils.makeRelativePath(context.cfg.getWorkingDirectory(), path);

                    // avoid duplicates
                    boolean found = false;
                    Location[] locations = libMeta.repo.getLibraryData().libraries.locations;
                    for (int j = 0; j < locations.length; ++j)
                    {
                        if (locations[j].location.equals(path))
                        {
                            found = true;
                            break;
                        }
                    }
                    if (found)
                    {
                        JOptionPane.showMessageDialog(directoryPicker.pane,
                                context.cfg.gs("Libraries.that.location.is.already.defined"),
                                context.cfg.gs("Libraries.select.new.location.path"), JOptionPane.ERROR_MESSAGE);
                        directoryPicker.directoryPathTextField.setText("");
                        directoryPicker.pane.requestFocus();
                    }
                    else
                        directoryPicker.directoryPathTextField.setText(path);
                }
            });

            directoryPicker.pane.addPropertyChangeListener(JOptionPane.VALUE_PROPERTY, ignored ->
            {
                if (directoryPicker.pane != null && directoryPicker.pane.getValue() != null)
                {
                    int selectedValue = (int) directoryPicker.pane.getValue();
                    if (selectedValue == JOptionPane.YES_OPTION)
                    {
                        String path = directoryPicker.directoryPathTextField.getText();
                        String min = directoryPicker.minSize.getText();
                        if (path.length() > 0 && min.length() > 0)
                        {
                            // add location to repository
                            Location loc = new Location();
                            loc.location = path;
                            loc.minimum = min + directoryPicker.scales.getSelectedItem();

                            Location[] locations = libMeta.repo.getLibraryData().libraries.locations;
                            int arraySize = locations.length + 1;
                            Location[] expanded = new Location[arraySize];
                            System.arraycopy(libMeta.repo.getLibraryData().libraries.locations, 0, expanded,
                                    0, libMeta.repo.getLibraryData().libraries.locations.length);
                            expanded[arraySize - 1] = loc;

                            libMeta.repo.getLibraryData().libraries.locations = expanded;
                            libMeta.setDataHasChanged();
                            configModel.fireTableRowsUpdated(currentConfigIndex, currentConfigIndex);

                            currentLocationIndex = arraySize - 1;
                            loadLocationsTab();

                            mf.tableLocations.changeSelection(currentLocationIndex, 0, false, false);

                            // select added Location row
                            int i = 0;
                            for (; i < mf.tableLocations.getRowCount(); ++i)
                            {
                                if (locationsTableModel.getValueAt(i, 0).equals(path))
                                    break;
                            }
                            if (i < mf.tableLocations.getRowCount())
                            {
                                mf.tableLocations.setRowSelectionInterval(i, i);
                            }
                        }
                    }
                }

                mf.buttonNew.setEnabled(true);
                mf.buttonCopy.setEnabled(true);
                mf.buttonDelete.setEnabled(true);
                mf.librariesConfigItems.setEnabled(true);
                mf.tabbedPaneLibrarySpaces.setEnabled(true);
                mf.buttonAddLocation.setEnabled(true);
                mf.saveButton.setEnabled(true);
                mf.cancelButton.setEnabled(true);
                directoryPicker.dialog.dispose();
                mf.buttonAddLocation.requestFocus();
                directoryPicker = null;
            });

            mf.buttonNew.setEnabled(false);
            mf.buttonCopy.setEnabled(false);
            mf.buttonDelete.setEnabled(false);
            mf.librariesConfigItems.setEnabled(false);
            mf.tabbedPaneLibrarySpaces.setEnabled(false);
            mf.buttonAddLocation.setEnabled(false);
            mf.saveButton.setEnabled(false);
            mf.cancelButton.setEnabled(false);
            directoryPicker.dialog.setVisible(true);
        }
    }

    private void actionLocationsRemove(ActionEvent e)
    {
        if (currentConfigIndex >= 0)
        {
            LibMeta libMeta = (LibMeta) configModel.getValueAt(currentConfigIndex, 0);
            int[] rows = mf.tableLocations.getSelectedRows();
            if (rows.length > 0)
            {
                int reply = JOptionPane.showConfirmDialog(mf, java.text.MessageFormat.format(context.cfg.gs("Libraries.remove.locations.from"),
                                rows.length, libMeta.description),
                        displayName, JOptionPane.YES_NO_OPTION);
                if (reply == JOptionPane.YES_OPTION)
                {
                    Location[] locations = libMeta.repo.getLibraryData().libraries.locations;
                    ArrayList<Location> locationsList = new ArrayList<>();
                    for (int i = 0; i < locations.length; ++i)
                    {
                        locationsList.add(locations[i]);
                    }
                    for (int i = rows.length - 1; i >= 0; --i)
                    {
                        locationsList.remove(rows[i]);
                    }
                    locations = new Location[locationsList.size()];
                    for (int i = 0; i < locationsList.size(); ++i)
                    {
                        locations[i] = locationsList.get(i);
                    }
                    libMeta.repo.getLibraryData().libraries.locations = locations;

                    libMeta.setDataHasChanged();
                    configModel.fireTableRowsUpdated(currentConfigIndex, currentConfigIndex);
                    mf.tableLocations.changeSelection(currentLocationIndex, 0, false, false);
                    loadLocationsTab();
                }
            }
        }
    }

    private void actionNewClicked(ActionEvent e)
    {
        // get ELS operationsUI/mode

        //------------------------------------------
        // NOTES: Libraries were designed to use the
        // generalTab cards but the panelLibraryCard
        // is the only card implemented so far.  So
        // the card selection logic is commented out
        // --> and some places assume that card only
        // --> and mainframe.topType visible = false
        // because it is unneeded with a single type
        //------------------------------------------
        //    int opt = JOptionPane.showConfirmDialog(mf, params, displayName, JOptionPane.OK_CANCEL_OPTION);
        //    if (opt == JOptionPane.YES_OPTION)

        if (configModel.findMeta(context.cfg.gs("Z.untitled"), null) == null)
        {
            String message = context.cfg.gs("Libraries.mode.select.type");
            Object[] var10000 = new Object[]{message, comboBoxMode};
            comboBoxMode.setSelectedIndex(0);
            boolean populate = false;
            message = context.cfg.gs("LibrariesUI.populate.new.library.with.default.values") + "\n\n";
            JCheckBox addBiblio = new JCheckBox("Add Pictures and Videos libraries", false);
            Object[] parms = new Object[]{message, addBiblio};
            int resp = JOptionPane.showConfirmDialog(context.mainFrame, parms, displayName, 1, 3);
            if (resp == JOptionPane.CANCEL_OPTION)
            {
                return;
            }
            if (resp == JOptionPane.YES_OPTION)
            {
                populate = true;
            }

            LibMeta libMeta = new LibMeta();
            Mode mode = modes[comboBoxMode.getSelectedIndex()];
            libMeta.description = context.cfg.gs("Z.untitled");
            libMeta.key = "";
            libMeta.path = "";
            libMeta.card = mode.card;
            libMeta.repo = new Repository(context, -1);
            libMeta.repo.createStructure();
            if (populate)
            {
                UUID uuid = UUID.randomUUID();
                libMeta.key = uuid.toString();
                libMeta.repo.getLibraries().key = uuid.toString();
                libMeta.repo.getLibraries().timeout = 15;
                libMeta.repo.getLibraries().temp_location = "output";
                libMeta.repo.getLibraries().ignore_patterns = new String[5];
                libMeta.repo.getLibraries().ignore_patterns[0] = "(?i)desktop\\.ini";
                libMeta.repo.getLibraries().ignore_patterns[1] = ".*\\.fuse.*";
                libMeta.repo.getLibraries().ignore_patterns[2] = ".*\\.srt";
                libMeta.repo.getLibraries().ignore_patterns[3] = "Thumbs\\.db";
                libMeta.repo.getLibraries().ignore_patterns[4] = "\\.DS_Store";
                libMeta.repo.getLibraries().skipOffline = true;
                if (addBiblio.isSelected())
                {
                    Location[] locations = new Location[1];
                    Location location = new Location();
                    location.location = "~";
                    location.minimum = "42GB";
                    locations[0] = location;
                    libMeta.repo.getLibraryData().libraries.locations = locations;
                    libMeta.repo.createLibrary("Pictures");
                    libMeta.repo.getLibraryData().libraries.bibliography[0].sources = new String[1];
                    libMeta.repo.getLibraryData().libraries.bibliography[0].sources[0] = "~/Pictures";
                    libMeta.repo.createLibrary("Videos");
                    libMeta.repo.getLibraryData().libraries.bibliography[1].sources = new String[1];
                    libMeta.repo.getLibraryData().libraries.bibliography[1].sources[0] = "~/Videos";
                    if (context.preferences.isUsersEnabled())
                    {
                        User user = new User(context);
                        user.setName(context.cfg.gs("LibrariesUI.userName"));
                        user.setType(0);
                        ArrayList<Grant> grantList = new ArrayList();
                        Grant grant = new Grant("Pictures");
                        grant.read = true;
                        grant.write = true;
                        grantList.add(grant);
                        grant = new Grant("Videos");
                        grant.read = true;
                        grant.write = true;
                        grantList.add(grant);
                        user.setLibraryGrants(uuid.toString(), grantList);
                        libMeta.repo.setUser(user);
                    }
                }
            }

            libMeta.setDataHasChanged();
            initNewCard();
            mf.buttonCopy.setEnabled(true);
            mf.buttonDelete.setEnabled(true);
            mf.saveButton.setEnabled(true);
            configModel.addRow(new Object[]{libMeta});
            currentConfigIndex = configModel.getRowCount() - 1;
            int saveCci = currentConfigIndex;
            loadGeneralTab();
            currentConfigIndex = saveCci;
            mf.tabbedPaneLibrarySpaces.setSelectedIndex(0);
            configItems.editCellAt(currentConfigIndex, 0);
            configItems.changeSelection(currentConfigIndex, 0, false, false);
            configItems.getEditorComponent().requestFocus();
            ((JTextField) configItems.getEditorComponent()).selectAll();
        }
        else
        {
            JOptionPane.showMessageDialog(mf, context.cfg.gs("Z.please.rename.the.existing") + context.cfg.gs("Z.untitled"),
                displayName, JOptionPane.WARNING_MESSAGE);
        }
    }

    private void actionOkClicked(ActionEvent e)
    {
        LibMeta libMeta = (LibMeta) configModel.getValueAt(currentConfigIndex, 0);

        int state = saveConfigurations();
        if (state < 0)
            return;

        savePreferences();

        int cci = configModel.findIndex(libMeta);
        if (cci >= 0)
        {
            currentConfigIndex = cci;
            configItems.setRowSelectionInterval(cci, cci);
            loadGeneralTab();
        }

        if (state > 0)
            mf.labelStatusMiddle.setText(context.cfg.gs("Libraries.libraries.changes.saved"));
        else
            mf.labelStatusMiddle.setText(context.cfg.gs("Libraries.libraries.changes.none"));
    }

    private void actionReadAllClicked(ActionEvent e)
    {
        if (currentConfigIndex >= 0 && currentConfigIndex < configModel.getRowCount())
        {
            LibMeta libMeta = (LibMeta) configModel.getValueAt(currentConfigIndex, 0);
            if (libMeta != null)
            {
                readAll = !readAll;
                for (int i = 0; i < mf.tableGrants.getRowCount(); ++i)
                {
                    grantsTableModel.setValueAt(readAll, i, 1);
                }
                if (!readAll)
                    writeAll = readAll;
            }
        }
    }

    private void actionSourcesAddClicked(ActionEvent e)
    {
        if (currentConfigIndex >= 0 && currentConfigIndex < configModel.getRowCount())
        {
            LibMeta libMeta = (LibMeta) configModel.getValueAt(currentConfigIndex, 0);
            if (libMeta.repo.getLibraryData().libraries.bibliography.length > 0 &&
                    currentLibraryIndex < libMeta.repo.getLibraryData().libraries.bibliography.length)
            {
                String name = biblioLibrariesTableModel.getValueAt(currentLibraryIndex, 0).toString();
                directoryPicker = new DirectoryPicker(context,
                        context.cfg.gs("Libraries.select.new.source.path"),
                        context.cfg.gs("Libraries.select.new.source") + ": " + libMeta.repo.getLibraryData().libraries.description +
                        ", " + name,
                        false, false, "");

                directoryPicker.browserSelectionButton.addActionListener(new ActionListener()
                {
                    @Override
                    public void actionPerformed(ActionEvent actionEvent)
                    {
                        boolean done = false;
                        boolean empty = false;
                        boolean isSubscriber = false;
                        int reply = JOptionPane.NO_OPTION;
                        if (context.browser.lastComponent != null)
                        {
                            try
                            {
                                // get selection(s)
                                ArrayList<Origin> origins = new ArrayList<Origin>();
                                isSubscriber = Origins.makeOriginsFromSelected(context, context.mainFrame, origins);

                                // there can be only one
                                if (origins != null && origins.size() > 0)
                                {
                                    int count = origins.size();
                                    Origin origin = origins.get(0);
                                    if (count != 1 || origin.getType() != NavTreeUserObject.REAL || !origin.tuo.isDir)
                                    {
                                        JOptionPane.showMessageDialog(directoryPicker.pane,
                                                context.cfg.gs(("Libraries.please.select.a.single.directory.to.add")),
                                                context.cfg.gs("Libraries.select.new.source.path"), JOptionPane.ERROR_MESSAGE);
                                    }
                                    else
                                    {
                                        // make path relative if possible
                                        String path;
                                        if (origin.tuo.isRemote)
                                        {
                                            path = context.cfg.makeRelativePathSubscriber(origin.getLocation());
                                            if (path.matches("^\\\\[a-zA-Z]:.*") || path.matches("^/[a-zA-Z]:.*"))
                                                path = path.substring(1);
                                        }
                                        else
                                            path = Utils.makeRelativePath(context.cfg.getWorkingDirectory(), origin.getLocation());

                                        // avoid duplicates
                                        boolean found = false;
                                        Library lib = libMeta.repo.getLibraryData().libraries.bibliography[currentLibraryIndex];
                                        for (int j = 0; j < lib.sources.length; ++j)
                                        {
                                            if (lib.sources[j].equals(path))
                                            {
                                                found = true;
                                                break;
                                            }
                                        }
                                        if (found)
                                        {
                                            JOptionPane.showMessageDialog(directoryPicker.pane,
                                                    context.cfg.gs("Libraries.that.source.is.already.defined"),
                                                    context.cfg.gs("Libraries.select.new.source.path"), JOptionPane.ERROR_MESSAGE);
                                            directoryPicker.directoryPathTextField.setText("");
                                            directoryPicker.pane.requestFocus();
                                        }
                                        else
                                        {
                                            // do origin repository and Libraries repository match?
                                            String key = origin.tuo.node.getMyRepo().getLibraryData().libraries.key;
                                            if (!libMeta.repo.getLibraryData().libraries.key.equals(key))
                                            {
                                                String name = libMeta.repo.getLibraryData().libraries.description;
                                                reply = JOptionPane.showConfirmDialog(directoryPicker.pane,
                                                        java.text.MessageFormat.format(context.cfg.gs("Libraries.selected.path.is.not.from.repository.continue"), name),
                                                        context.cfg.gs("Libraries.select.new.source.path"), JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                                                //if (reply == JOptionPane.YES_OPTION)
                                                    done = true;
                                            }
                                            else
                                            {
                                                // confirm using Browser selection
                                                directoryPicker.pane.requestFocus();
                                                String which = (isSubscriber) ? context.cfg.gs("Z.subscriber") : context.cfg.gs("Z.publisher");
                                                String message = MessageFormat.format(context.cfg.gs("Libraries.use.selected.item"), which);
                                                reply = JOptionPane.showConfirmDialog(directoryPicker.pane, message,
                                                        context.cfg.gs("Libraries.select.new.source.path"), JOptionPane.YES_NO_OPTION);
                                                done = true;
                                            }
                                        }

                                        if (reply == JOptionPane.YES_OPTION)
                                            directoryPicker.directoryPathTextField.setText(path);
                                    }
                                }
                                else
                                    empty = true;
                            }
                            catch (Exception e)
                            {
                                String msg = context.cfg.gs("Z.exception") + " " + Utils.getStackTrace(e);
                                if (e.getMessage() == null || !e.getMessage().equals("HANDLED_INTERNALLY"))
                                {
                                    if (context.navigator != null)
                                    {
                                        logger.error(msg);
                                        JOptionPane.showMessageDialog(directoryPicker.pane, msg,
                                                context.cfg.gs("Libraries.select.new.source.path"), JOptionPane.ERROR_MESSAGE);
                                    }
                                    else
                                        logger.error(msg);
                                }
                                else
                                    logger.error(msg);
                            }
                        }
                        else
                            empty = true;

                        if (empty)
                        {
                            JOptionPane.showMessageDialog(directoryPicker.pane, context.cfg.gs("Libraries.nothing.selected.in.browser"),
                                    context.cfg.gs("Libraries.select.new.source.path"), JOptionPane.WARNING_MESSAGE);
                        }
                    }
                });

                directoryPicker.directorySelectionButton.addActionListener(new ActionListener()
                {
                    @Override
                    public void actionPerformed(ActionEvent actionEvent)
                    {
                        String path = directorySystemPicker(context.cfg.gs("Libraries.select.new.source.path"));
                        path = Utils.makeRelativePath(context.cfg.getWorkingDirectory(), path);

                        // avoid duplicates
                        boolean found = false;
                        Library lib = libMeta.repo.getLibraryData().libraries.bibliography[currentLibraryIndex];
                        for (int j = 0; j < lib.sources.length; ++j)
                        {
                            if (lib.sources[j].equals(path))
                            {
                                found = true;
                                break;
                            }
                        }
                        if (found)
                        {
                            JOptionPane.showMessageDialog(directoryPicker.pane,
                                    context.cfg.gs("Libraries.that.source.is.already.defined"),
                                    context.cfg.gs("Libraries.select.new.source.path"), JOptionPane.ERROR_MESSAGE);
                            directoryPicker.directoryPathTextField.setText("");
                            directoryPicker.pane.requestFocus();
                        }
                        else
                            directoryPicker.directoryPathTextField.setText(path);
                    }
                });

                directoryPicker.pane.addPropertyChangeListener(JOptionPane.VALUE_PROPERTY, ignored ->
                {
                    if (directoryPicker.pane != null && directoryPicker.pane.getValue() != null)
                    {
                        int selectedValue = (int) directoryPicker.pane.getValue();
                        if (selectedValue == JOptionPane.YES_OPTION)
                        {
                            Library lib = libMeta.repo.getLibraryData().libraries.bibliography[currentLibraryIndex];
                            String path = directoryPicker.directoryPathTextField.getText();
                            if (path != null && path.length() > 0)
                            {
                                int arraySize = lib.sources.length + 1;
                                String[] expanded = new String[arraySize];
                                System.arraycopy(lib.sources, 0, expanded,
                                        0, lib.sources.length);
                                expanded[arraySize - 1] = path;
                                lib.sources = expanded;
                                listSourcesModel.addElement(path);
                                libMeta.setDataHasChanged();
                                configModel.fireTableRowsUpdated(currentConfigIndex, currentConfigIndex);
                            }
                            currentSourceIndex = lib.sources.length - 1;
                            loadSources();
                            mf.listSources.setSelectedIndex(currentSourceIndex);
                        }
                    }

                    mf.buttonNew.setEnabled(true);
                    mf.buttonCopy.setEnabled(true);
                    mf.buttonDelete.setEnabled(true);
                    mf.librariesConfigItems.setEnabled(true);
                    mf.tabbedPaneLibrarySpaces.setEnabled(true);
                    mf.tableBiblioLibraries.setEnabled(true);
                    mf.buttonAddLibrary.setEnabled(true);
                    mf.buttonRemoveLibrary.setEnabled(true);
                    mf.buttonAddSource.setEnabled(true);
                    mf.saveButton.setEnabled(true);
                    mf.cancelButton.setEnabled(true);
                    directoryPicker.dialog.dispose();
                    mf.buttonAddSource.requestFocus();
                    directoryPicker = null;
                });

                mf.buttonNew.setEnabled(false);
                mf.buttonCopy.setEnabled(false);
                mf.buttonDelete.setEnabled(false);
                mf.librariesConfigItems.setEnabled(false);
                mf.tabbedPaneLibrarySpaces.setEnabled(false);
                mf.tableBiblioLibraries.setEnabled(false);
                mf.buttonAddLibrary.setEnabled(false);
                mf.buttonRemoveLibrary.setEnabled(false);
                mf.buttonAddSource.setEnabled(false);
                mf.saveButton.setEnabled(false);
                mf.cancelButton.setEnabled(false);
                directoryPicker.dialog.setVisible(true);
            }
        }
    }

    private void actionSourcesDown(ActionEvent e)
    {
        if (currentConfigIndex >= 0)
        {
            LibMeta libMeta = (LibMeta) configModel.getValueAt(currentConfigIndex, 0);
            int[] rows = mf.listSources.getSelectedIndices();
            if (rows.length > 1)
            {
                JOptionPane.showMessageDialog(mf, context.cfg.gs("Libraries.please.select.a.single.source.to.move"), displayName, JOptionPane.INFORMATION_MESSAGE);
            }
            else if (rows.length == 1)
            {
                int row = rows[0];
                String[] sources = libMeta.repo.getLibraryData().libraries.bibliography[currentLibraryIndex].sources;
                if (row >= 0 && row < sources.length - 1)
                {
                    mf.listSources.requestFocus();

                    String s1 = sources[row];
                    String s2 = sources[row + 1];
                    sources[row + 1] = s1;
                    sources[row] = s2;
                    libMeta.repo.getLibraryData().libraries.bibliography[currentLibraryIndex].sources = sources;
                    libMeta.setDataHasChanged();
                    configModel.fireTableRowsUpdated(currentConfigIndex, currentConfigIndex);
                    currentSourceIndex = row + 1;
                    loadSources();
                    mf.listSources.setSelectedIndex(currentSourceIndex);
                }
            }
        }
    }

    private void actionSourcesMultiClicked(ActionEvent e)
    {
        if (currentConfigIndex >= 0 && currentConfigIndex < configModel.getRowCount())
        {
            LibMeta libMeta = (LibMeta) configModel.getValueAt(currentConfigIndex, 0);
            if (libMeta.repo.getLibraryData().libraries.bibliography.length > 0 &&
                    currentLibraryIndex < libMeta.repo.getLibraryData().libraries.bibliography.length)
            {
                directoryPicker = new DirectoryPicker(context,
                        context.cfg.gs("Libraries.select.new.multiple.source.path"),
                        MessageFormat.format(context.cfg.gs("Libraries.select.new.multiple.source"), libMeta.repo.getLibraryData().libraries.description),
                        false, true, "");

                directoryPicker.browserSelectionButton.addActionListener(new ActionListener()
                {
                    @Override
                    public void actionPerformed(ActionEvent actionEvent)
                    {
                        boolean done = false;
                        boolean empty = false;
                        boolean isSubscriber = false;
                        int reply = JOptionPane.NO_OPTION;
                        if (context.browser.lastComponent != null)
                        {
                            try
                            {
                                // get selection(s)
                                ArrayList<Origin> origins = new ArrayList<Origin>();
                                isSubscriber = Origins.makeOriginsFromSelected(context, context.mainFrame, origins);

                                // there can be only one
                                if (origins != null && origins.size() > 0)
                                {
                                    int count = origins.size();
                                    Origin origin = origins.get(0);
                                    if (count != 1 || origin.getType() != NavTreeUserObject.REAL || !origin.tuo.isDir)
                                    {
                                        JOptionPane.showMessageDialog(directoryPicker.pane,
                                                context.cfg.gs("Libraries.please.select.a.single.directory.to.add"),
                                                context.cfg.gs("Libraries.select.new.multiple.source.path"), JOptionPane.ERROR_MESSAGE);
                                    }
                                    else
                                    {
                                        // make path relative if possible
                                        String path;
                                        if (origin.tuo.isRemote)
                                            path = origin.getLocation();
                                        else
                                            path = Utils.makeRelativePath(context.cfg.getWorkingDirectory(), origin.getLocation());

                                        // avoid duplicates
                                        boolean found = false;
                                        Library lib = libMeta.repo.getLibraryData().libraries.bibliography[currentLibraryIndex];
                                        for (int j = 0; j < lib.sources.length; ++j)
                                        {
                                            if (lib.sources[j].equals(path))
                                            {
                                                found = true;
                                                break;
                                            }
                                        }
                                        if (found)
                                        {
                                            JOptionPane.showMessageDialog(directoryPicker.pane,
                                                    context.cfg.gs("Libraries.that.source.is.already.defined"),
                                                    context.cfg.gs("Libraries.select.new.multiple.source.path"), JOptionPane.ERROR_MESSAGE);
                                            directoryPicker.directoryPathTextField.setText("");
                                            directoryPicker.pane.requestFocus();
                                        }
                                        else
                                        {
                                            // do origin repository and Libraries repository match?
                                            String key = origin.tuo.node.getMyRepo().getLibraryData().libraries.key;
                                            if (!libMeta.repo.getLibraryData().libraries.key.equals(key))
                                            {
                                                String name = libMeta.repo.getLibraryData().libraries.description;
                                                reply = JOptionPane.showConfirmDialog(directoryPicker.pane,
                                                        java.text.MessageFormat.format(context.cfg.gs("Libraries.selected.path.is.not.from.repository.continue"), name),
                                                        context.cfg.gs("Libraries.select.new.multiple.source.path"), JOptionPane.YES_NO_OPTION);
                                                //if (reply == JOptionPane.YES_OPTION)
                                                    done = true;
                                            }
                                            else
                                            {
                                                // confirm using Browser selection
                                                directoryPicker.pane.requestFocus();
                                                String which = (isSubscriber) ? context.cfg.gs("Z.subscriber") : context.cfg.gs("Z.publisher");
                                                String message = MessageFormat.format(context.cfg.gs("Libraries.use.selected.item"), which);
                                                reply = JOptionPane.showConfirmDialog(directoryPicker.pane, message,
                                                        context.cfg.gs("Libraries.select.new.multiple.source.path"), JOptionPane.YES_NO_OPTION);
                                                done = true;
                                            }
                                        }

                                        if (reply == JOptionPane.YES_OPTION)
                                            directoryPicker.directoryPathTextField.setText(path);
                                    }
                                }
                                else
                                    empty = true;
                            }
                            catch (Exception e)
                            {
                                String msg = context.cfg.gs("Z.exception") + " " + Utils.getStackTrace(e);
                                if (e.getMessage() == null || !e.getMessage().equals("HANDLED_INTERNALLY"))
                                {
                                    if (context.navigator != null)
                                    {
                                        logger.error(msg);
                                        JOptionPane.showMessageDialog(directoryPicker.pane, msg,
                                                context.cfg.gs("Libraries.select.new.multiple.source.path"), JOptionPane.ERROR_MESSAGE);
                                    }
                                    else
                                        logger.error(msg);
                                }
                                else
                                    logger.error(msg);
                            }
                        }
                        else
                            empty = true;

                        if (empty)
                        {
                            JOptionPane.showMessageDialog(directoryPicker.pane, context.cfg.gs("Libraries.nothing.selected.in.browser"),
                                    context.cfg.gs("Libraries.select.new.multiple.source.path"), JOptionPane.WARNING_MESSAGE);
                        }
                    }
                });

                directoryPicker.directorySelectionButton.addActionListener(new ActionListener()
                {
                    @Override
                    public void actionPerformed(ActionEvent actionEvent)
                    {
                        String path = directorySystemPicker(context.cfg.gs("Libraries.select.new.multiple.source.path"));
                        path = Utils.makeRelativePath(context.cfg.getWorkingDirectory(), path);

                        // avoid duplicates
                        boolean found = false;
                        Library lib = libMeta.repo.getLibraryData().libraries.bibliography[currentLibraryIndex];
                        for (int j = 0; j < lib.sources.length; ++j)
                        {
                            if (lib.sources[j].equals(path))
                            {
                                found = true;
                                break;
                            }
                        }
                        if (found)
                        {
                            JOptionPane.showMessageDialog(directoryPicker.pane,
                                    context.cfg.gs("Libraries.that.source.is.already.defined"),
                                    context.cfg.gs("Libraries.select.new.multiple.source.path"), JOptionPane.ERROR_MESSAGE);
                            directoryPicker.directoryPathTextField.setText("");
                            directoryPicker.pane.requestFocus();
                        }
                        else
                            directoryPicker.directoryPathTextField.setText(path);
                    }
                });

                directoryPicker.allCheckbox.addActionListener(new ActionListener()
                {
                    @Override
                    public void actionPerformed(ActionEvent actionEvent)
                    {
                        boolean sense = directoryPicker.allCheckbox.isSelected();
                        for (int i = 0; i < librarySelectorTableModel.getRowCount(); ++i)
                        {
                            librarySelectors[i].selected = sense;
                        }
                        librarySelectorTableModel.fireTableDataChanged();
                    }
                });

                directoryPicker.pane.addPropertyChangeListener(JOptionPane.VALUE_PROPERTY, ignored ->
                {
                    if (directoryPicker.pane != null && directoryPicker.pane.getValue() != null)
                    {
                        int selectedValue = (int) directoryPicker.pane.getValue();
                        if (selectedValue == JOptionPane.YES_OPTION)
                        {
                            String path = directoryPicker.directoryPathTextField.getText();
                            if (path != null && path.length() > 0)
                            {
                                try
                                {
                                    // add location to selected libraries
                                    for (int i = 0; i < librarySelectors.length; ++i)
                                    {
                                        if (librarySelectors[i].selected)
                                        {
                                            Library lib = libMeta.repo.getLibrary(librarySelectors[i].name);
                                            if (lib != null)
                                            {
                                                String source = path + libMeta.repo.getSeparator() + lib.name;
                                                boolean found = false;
                                                // avoid adding a duplicate
                                                for (int j = 0; j < lib.sources.length; ++j)
                                                {
                                                    if (lib.sources[j].equals(source))
                                                    {
                                                        found = true;
                                                        break;
                                                    }
                                                }
                                                if (!found)
                                                {
                                                    int srcSize = lib.sources.length + 1;
                                                    String[] expSources = new String[srcSize];
                                                    System.arraycopy(lib.sources, 0, expSources, 0, lib.sources.length);
                                                    expSources[srcSize - 1] = source;
                                                    lib.sources = expSources;
                                                    libMeta.setDataHasChanged();
                                                    configModel.fireTableRowsUpdated(currentConfigIndex, currentConfigIndex);
                                                }
                                                else
                                                {
                                                    if (!dontAsk)
                                                    {
                                                        Object[] opts = {context.cfg.gs("Z.ok"), context.cfg.gs("Z.dont.ask.again")};
                                                        int reply = JOptionPane.showOptionDialog(directoryPicker.pane,
                                                                java.text.MessageFormat.format(context.cfg.gs("Libraries.select.new.multiple.already.defined"), source, lib.name),
                                                                context.cfg.gs("Libraries.select.new.multiple.source.path"),
                                                                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE, null, opts, opts[0]);
                                                        if (reply == JOptionPane.NO_OPTION)
                                                            dontAsk = true;
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                catch (MungeException me)
                                {
                                    // should never happen
                                }

                                loadSources();
                            }
                        }
                    }

                    mf.buttonNew.setEnabled(true);
                    mf.buttonCopy.setEnabled(true);
                    mf.buttonDelete.setEnabled(true);
                    mf.librariesConfigItems.setEnabled(true);
                    mf.tabbedPaneLibrarySpaces.setEnabled(true);
                    mf.tableBiblioLibraries.setEnabled(true);
                    mf.buttonAddLibrary.setEnabled(true);
                    mf.buttonRemoveLibrary.setEnabled(true);
                    mf.buttonAddSource.setEnabled(true);
                    mf.saveButton.setEnabled(true);
                    mf.cancelButton.setEnabled(true);
                    directoryPicker.dialog.dispose();
                    mf.buttonAddMultiSource.requestFocus();
                    directoryPicker = null;
                });

                // load libraries table
                if (libMeta.repo != null &&
                        libMeta.repo.getLibraryData().libraries.bibliography != null && libMeta.repo.getLibraryData().libraries.bibliography.length > 0)
                {
                    Library[] biblio = libMeta.repo.getLibraryData().libraries.bibliography;
                    librarySelectors = new LibrarySelector[biblio.length];
                    librarySelectorTableModel = new LibrarySelectorTableModel(context, librarySelectors);
                    for (int i = 0; i < biblio.length; ++i)
                    {
                        LibrarySelector libSel = new LibrarySelector(biblio[i].name);
                        librarySelectors[i] = libSel;
                    }
                    Arrays.sort(librarySelectors);
                }
                else
                {
                    librarySelectors = new LibrarySelector[0];
                    librarySelectorTableModel = new LibrarySelectorTableModel(context, null);
                }
                directoryPicker.table.setModel(librarySelectorTableModel);

                // setup columns
                TableColumn column = directoryPicker.table.getColumnModel().getColumn(0);
                column.setResizable(false);
                column.setWidth(32);
                column.setPreferredWidth(32);
                column.setMaxWidth(32);
                column.setMinWidth(32);
                column = directoryPicker.table.getColumnModel().getColumn(1);
                column.setResizable(false);

                mf.buttonNew.setEnabled(false);
                mf.buttonCopy.setEnabled(false);
                mf.buttonDelete.setEnabled(false);
                mf.librariesConfigItems.setEnabled(false);
                mf.tabbedPaneLibrarySpaces.setEnabled(false);
                mf.tableBiblioLibraries.setEnabled(false);
                mf.buttonAddLibrary.setEnabled(false);
                mf.buttonRemoveLibrary.setEnabled(false);
                mf.buttonAddSource.setEnabled(false);
                mf.saveButton.setEnabled(false);
                mf.cancelButton.setEnabled(false);
                directoryPicker.dialog.setVisible(true);
            }
        }
    }

    private void actionSourcesRemove(ActionEvent e)
    {
        if (currentConfigIndex >= 0)
        {
            LibMeta libMeta = (LibMeta) configModel.getValueAt(currentConfigIndex, 0);
            int[] rows = mf.listSources.getSelectedIndices();
            if (rows.length > 0)
            {
                int reply = JOptionPane.showConfirmDialog(mf, java.text.MessageFormat.format(context.cfg.gs("Libraries.remove.sources.from.library"),
                                rows.length, libMeta.description, libMeta.repo.getLibraryData().libraries.bibliography[currentLibraryIndex].name),
                        displayName, JOptionPane.YES_NO_OPTION);
                if (reply == JOptionPane.YES_OPTION)
                {
                    String[] sources = libMeta.repo.getLibraryData().libraries.bibliography[currentLibraryIndex].sources;
                    ArrayList<String> sourcesList = new ArrayList<>();
                    for (int i = 0; i < sources.length; ++i)
                    {
                        sourcesList.add(sources[i]);
                    }
                    for (int i = rows.length - 1; i >= 0; --i)
                    {
                        sourcesList.remove(rows[i]);
                    }
                    sources = new String[sourcesList.size()];
                    for (int i = 0; i < sourcesList.size(); ++i)
                    {
                        sources[i] = sourcesList.get(i);
                    }
                    libMeta.repo.getLibraryData().libraries.bibliography[currentLibraryIndex].sources = sources;

                    libMeta.setDataHasChanged();
                    configModel.fireTableRowsUpdated(currentConfigIndex, currentConfigIndex);
                    loadSources();
                    mf.tableLocations.changeSelection(currentLocationIndex, 0, false, false);
                }
            }
        }
    }

    private void actionSourcesUp(ActionEvent e)
    {
        if (currentConfigIndex >= 0)
        {
            LibMeta libMeta = (LibMeta) configModel.getValueAt(currentConfigIndex, 0);
            int[] rows = mf.listSources.getSelectedIndices();
            if (rows.length > 1)
            {
                JOptionPane.showMessageDialog(mf, context.cfg.gs("Libraries.please.select.a.single.source.to.move"), displayName, JOptionPane.INFORMATION_MESSAGE);
            }
            else if (rows.length == 1)
            {
                int row = rows[0];
                if (row > 0)
                {
                    mf.listSources.requestFocus();

                    String[] sources = libMeta.repo.getLibraryData().libraries.bibliography[currentLibraryIndex].sources;
                    String s1 = sources[row];
                    String s2 = sources[row - 1];
                    sources[row - 1] = s1;
                    sources[row] = s2;
                    libMeta.repo.getLibraryData().libraries.bibliography[currentLibraryIndex].sources = sources;
                    libMeta.setDataHasChanged();
                    configModel.fireTableRowsUpdated(currentConfigIndex, currentConfigIndex);
                    currentSourceIndex = row - 1;
                    loadSources();
                    mf.listSources.setSelectedIndex(currentSourceIndex);
                }
            }
        }
    }

    private void actionSelectTempLocationClicked(ActionEvent e)
    {
        if (currentConfigIndex >= 0 && currentConfigIndex < configModel.getRowCount())
        {
            LibMeta libMeta = (LibMeta) configModel.getValueAt(currentConfigIndex, 0);
            directoryPicker = new DirectoryPicker(context, context.cfg.gs("Libraries.select.temp.location.path"),
                    context.cfg.gs("Libraries.select.temp.location") + ": " + libMeta.repo.getLibraryData().libraries.description,
                    false, false, ((LibMeta) configModel.getValueAt(currentConfigIndex, 0)).repo.getLibraryData().libraries.temp_location);

            directoryPicker.browserSelectionButton.addActionListener(new ActionListener()
            {
                @Override
                public void actionPerformed(ActionEvent actionEvent)
                {
                    boolean done = false;
                    boolean empty = false;
                    boolean isSubscriber = false;
                    int reply = JOptionPane.NO_OPTION;
                    if (context.browser.lastComponent != null)
                    {
                        try
                        {
                            // get selection(s)
                            ArrayList<Origin> origins = new ArrayList<Origin>();
                            isSubscriber = Origins.makeOriginsFromSelected(context, context.mainFrame, origins);

                            // there can be only one
                            if (origins != null && origins.size() > 0)
                            {
                                int count = origins.size();
                                Origin origin = origins.get(0);
                                if (count != 1 || origin.getType() != NavTreeUserObject.REAL || !origin.tuo.isDir)
                                {
                                    JOptionPane.showMessageDialog(directoryPicker.pane,
                                            context.cfg.gs(("Libraries.please.select.a.single.directory.to.add")),
                                            context.cfg.gs("Libraries.select.temp.location.path"), JOptionPane.ERROR_MESSAGE);
                                }
                                else
                                {
                                    // make path relative if possible
                                    String path;
                                    if (origin.tuo.isRemote)
                                        path = origin.getLocation();
                                    else
                                        path = Utils.makeRelativePath(context.cfg.getWorkingDirectory(), origin.getLocation());

                                    // do origin repository and Libraries repository match?
                                    String key = origin.tuo.node.getMyRepo().getLibraryData().libraries.key;
                                    if (!libMeta.repo.getLibraryData().libraries.key.equals(key))
                                    {
                                        String name = libMeta.repo.getLibraryData().libraries.description;
                                        reply = JOptionPane.showConfirmDialog(directoryPicker.pane,
                                                java.text.MessageFormat.format(context.cfg.gs("Libraries.selected.path.is.not.from.repository.continue"), name),
                                                context.cfg.gs("Libraries.select.temp.location.path"), JOptionPane.YES_NO_OPTION);
                                        //if (reply == JOptionPane.YES_OPTION)
                                            done = true;
                                    }
                                    else
                                    {
                                        // confirm using Browser selection
                                        directoryPicker.pane.requestFocus();
                                        String which = (isSubscriber) ? context.cfg.gs("Z.subscriber") : context.cfg.gs("Z.publisher");
                                        String message = MessageFormat.format(context.cfg.gs("Libraries.use.selected.item"), which);
                                        reply = JOptionPane.showConfirmDialog(directoryPicker.pane, message,
                                                context.cfg.gs("Libraries.select.temp.location.path"), JOptionPane.YES_NO_OPTION);
                                        done = true;
                                    }

                                    if (reply == JOptionPane.YES_OPTION)
                                        directoryPicker.directoryPathTextField.setText(path);
                                }
                            }
                            else
                                empty = true;
                        }
                        catch (Exception e)
                        {
                            String msg = context.cfg.gs("Z.exception") + " " + Utils.getStackTrace(e);
                            if (e.getMessage() == null || !e.getMessage().equals("HANDLED_INTERNALLY"))
                            {
                                if (context.navigator != null)
                                {
                                    logger.error(msg);
                                    JOptionPane.showMessageDialog(directoryPicker.pane, msg,
                                            context.cfg.gs("Libraries.select.temp.location.path"), JOptionPane.ERROR_MESSAGE);
                                }
                                else
                                    logger.error(msg);
                            }
                            else
                                logger.error(msg);
                        }
                    }
                    else
                        empty = true;

                    if (empty)
                    {
                        JOptionPane.showMessageDialog(directoryPicker.pane, context.cfg.gs("Libraries.nothing.selected.in.browser"),
                                context.cfg.gs("Libraries.select.temp.location.path"), JOptionPane.WARNING_MESSAGE);
                    }
                }
            });

            directoryPicker.directorySelectionButton.addActionListener(new ActionListener()
            {
                @Override
                public void actionPerformed(ActionEvent actionEvent)
                {
                    String path = directorySystemPicker(context.cfg.gs("Libraries.select.temp.location.path"));
                    path = Utils.makeRelativePath(context.cfg.getWorkingDirectory(), path);
                    directoryPicker.directoryPathTextField.setText(path);
                }
            });

            directoryPicker.pane.addPropertyChangeListener(JOptionPane.VALUE_PROPERTY, ignored ->
            {
                if (directoryPicker.pane != null && directoryPicker.pane.getValue() != null)
                {
                    int selectedValue = (int) directoryPicker.pane.getValue();
                    if (selectedValue == JOptionPane.YES_OPTION)
                    {
                        String path = directoryPicker.directoryPathTextField.getText();
                        if (path.length() > 0)
                        {
                            mf.textFieldTempLocation.setText(path);
                            mf.textFieldTempLocation.postActionEvent(); // like pressing Enter in case the user doesn't
                            libMeta.setDataHasChanged();
                            configModel.fireTableRowsUpdated(currentConfigIndex, currentConfigIndex);
                        }
                    }
                }

                mf.buttonNew.setEnabled(true);
                mf.buttonCopy.setEnabled(true);
                mf.buttonDelete.setEnabled(true);
                mf.librariesConfigItems.setEnabled(true);
                mf.tabbedPaneLibrarySpaces.setEnabled(true);
                mf.saveButton.setEnabled(true);
                mf.cancelButton.setEnabled(true);
                directoryPicker.dialog.dispose();
                mf.textFieldTempLocation.requestFocus();
                directoryPicker = null;
            });

            mf.buttonNew.setEnabled(false);
            mf.buttonCopy.setEnabled(false);
            mf.buttonDelete.setEnabled(false);
            mf.librariesConfigItems.setEnabled(false);
            mf.tabbedPaneLibrarySpaces.setEnabled(false);
            mf.saveButton.setEnabled(false);
            mf.cancelButton.setEnabled(false);
            directoryPicker.dialog.setVisible(true);
        }
    }

    private void actionUserLibAddClicked(ActionEvent e)
    {
        int configIndex = configItems.getSelectedRow();
        if (configIndex < 0)
            return;

        LibMeta libMeta = (LibMeta) configModel.getValueAt(configIndex, 0);
        if (libMeta != null)
        {
            getRepositories();
            if (repositories != null)
            {
                // remove any Library the user already has Grants for
                ArrayList<Repository> addList = new ArrayList<>();
                for (Repository repository : repositories.getRepoList())
                {
                    if (libMeta.repo.getUser().findGrants(repository.getLibraryData().libraries.key) == null)
                    {
                        addList.add(repository);
                    }
                }
                if (addList.isEmpty())
                {
                    JOptionPane.showMessageDialog(context.mainFrame, context.cfg.gs("LibrariesUI.no.more.libraries.to.add"));
                    return;
                }

                Object[] objList = addList.toArray();
                String msg = context.cfg.gs("LibrariesUI.select.library.to.configure.grants");
                String note = context.cfg.gs("LibrariesUI.select.library.to.configure.note");
                JList list = new JList(objList);
                list.setVisibleRowCount(10);
                list.setSelectedIndex(0);
                JScrollPane scrollPane = new JScrollPane();
                scrollPane.setViewportView(list);
                Object[] params = {msg, note, scrollPane};
                int act = JOptionPane.showConfirmDialog(context.mainFrame, params, context.cfg.gs("LibrariesUI.resources"),
                        JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
                if (act == JOptionPane.OK_OPTION)
                {
                    if (list.getSelectedIndex() > -1)
                    {
                        libMeta.setDataHasChanged();
                        Repository repo = (Repository) list.getSelectedValue();
                        libMeta.repo.getUser().getResources().add(new Grants(repo.getLibraryData().libraries.key));
                        mergeLibraries(repo.getLibraryData().libraries.key);

                        configIndex = configItems.getSelectedRow();
                        configModel.fireTableRowsUpdated(configIndex, configIndex);
                        loadUserTab(); // loads Grants[0]

                        int grantsIndex = libMeta.repo.getUser().findGrantsIndex(repo.getLibraryData().libraries.key);
                        loadGrants(grantsIndex); // load the Grants for the added Library
                        mf.tableGrants.setModel(grantsTableModel);
                        setUserGrantsColumns();
                    }
                }
            }
        }
    }

    private void actionUserLibDeleteClicked(ActionEvent e)
    {
        int index = mf.comboBoxLibraries.getSelectedIndex();
        if (index >= 0)
        {
            int configIndex = configItems.getSelectedRow();
            if (configIndex < 0)
                return;
            LibMeta libMeta = (LibMeta) configModel.getValueAt(configIndex, 0);

            String msg = MessageFormat.format(context.cfg.gs("LibrariesUI.are.you.sure.you.want.to.remove.access.to.from"),
                    mf.comboBoxLibraries.getSelectedItem().toString(), libMeta.repo.getUser().getName()) + "?  ";
            int reply = JOptionPane.showConfirmDialog(mf, msg, context.cfg.gs("LibrariesUI.resources"), JOptionPane.YES_NO_OPTION);
            if (reply == JOptionPane.YES_OPTION)
            {
                int grantsIndex = libMeta.repo.getUser().findGrantsIndex(((LibraryMapping)mf.comboBoxLibraries.getSelectedItem()).key);
                if (grantsIndex > -1)
                {
                    libMeta.repo.getUser().getResources().remove(grantsIndex);
                    libMeta.setDataHasChanged();
                    mf.comboBoxLibraries.setSelectedIndex(0);
                    loadComboBoxLibraries();
                    loadGrants(0);
                    configModel.fireTableRowsUpdated(configIndex, configIndex);
                }
            }
        }
    }

    private void actionUserLibUpdateClicked(ActionEvent e)
    {
        int index = mf.comboBoxLibraries.getSelectedIndex();
        if (index >= 0)
        {
            int configIndex = configItems.getSelectedRow();
            if (configIndex < 0)
                return;
            LibMeta libMeta = (LibMeta) configModel.getValueAt(configIndex, 0);
            if (libMeta != null)
            {
                String grantsKey = ((LibraryMapping)mf.comboBoxLibraries.getSelectedItem()).key;
                int grantsIndex = libMeta.repo.getUser().findGrantsIndex(grantsKey);
                if (grantsIndex > -1)
                {
                    boolean changed = mergeLibraries(((LibraryMapping)mf.comboBoxLibraries.getSelectedItem()).key);

                    configModel.fireTableRowsUpdated(configIndex, configIndex);
                    loadUserTab();

                    grantsIndex = -1;
                    ArrayList<Grants> grants = libMeta.repo.getUser().getResources();
                    for (int i = 0; i < grants.size(); i++)
                    {
                        if (grants.get(i).getKey().equals(grantsKey))
                        {
                            grantsIndex = i;
                            break;
                        }
                    }
                    if (grantsIndex < 0)
                        grantsIndex = 0;

                    loadGrants(grantsIndex);
                    mf.tableGrants.setModel(grantsTableModel);
                    setUserGrantsColumns();
                    if (changed)
                        libMeta.setDataHasChanged();
                }
            }
        }
    }

    private void actionUndoClicked(ActionEvent e)
    {
        if (checkForChanges())
        {
            Object[] opts = {context.cfg.gs("Z.yes"), context.cfg.gs("Z.no")};
            int reply = JOptionPane.showOptionDialog(context.mainFrame,
                    context.cfg.gs("Z.cancel.all.changes"),
                    context.cfg.gs("Navigator.splitPane.Libraries.tab.title"), JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE,
                    null, opts, opts[1]);
            if (reply == JOptionPane.YES_OPTION)
            {
                cancelChanges();
            }
        }
        else
            mf.labelStatusMiddle.setText(context.cfg.gs("Libraries.nothing.to.undo"));
    }

    private void actionWriteAllClicked(ActionEvent e)
    {
        LibMeta libMeta = (LibMeta) configModel.getValueAt(currentConfigIndex, 0);
        if (libMeta != null)
        {
            writeAll = !writeAll;
            for (int i = 0; i < mf.tableGrants.getRowCount(); ++i)
            {
                grantsTableModel.setValueAt(writeAll, i, 2);
            }
            if (writeAll)
                readAll = writeAll;
        }
    }

    private void cancelChanges()
    {
        LibMeta libMeta = (LibMeta) configModel.getValueAt(currentConfigIndex, 0);

        if (deletedLibraries.size() > 0)
            deletedLibraries = new ArrayList<LibMeta>();

        currentConfigIndex = 0;
        currentLocationIndex = 0;
        currentLibraryIndex = 0;
        currentSourceIndex = 0;

        loadConfigurations();

        int cci = configModel.findIndex(libMeta);
        if (cci >= 0)
            configItems.setRowSelectionInterval(cci, cci);

        mf.labelStatusMiddle.setText(context.cfg.gs("Libraries.libraries.changes.cancelled"));
    }

    public void cardShown(ComponentEvent e)
    {
        // other cards not implemented, but can be
    }

    public boolean checkForChanges()
    {
        if (!deletedLibraries.isEmpty())
            return true;

        for (int i = 0; i < configModel.getRowCount(); ++i)
        {
            if (((LibMeta) configModel.getValueAt(i, 0)).isDataChanged())
            {
                return true;
            }
        }
        return false;
    }

    private String directorySystemPicker(String title)
    {
        String path = "";
        JFileChooser fc = new JFileChooser();
        fc.setFileHidingEnabled(false);
        fc.setDialogTitle(title);

        fc.setFileFilter(new FileFilter()
        {
            @Override
            public boolean accept(File file)
            {
                if (file.isDirectory())
                    return true;
                return false;
            }

            @Override
            public String getDescription()
            {
                String desc = context.cfg.gs("Libraries.select.directory");
                return desc;
            }
        });

        fc.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        fc.setAcceptAllFileFilterUsed(false);

        File dir;
        File file;
        if (lastDirectory != null)
        {
            fc.setCurrentDirectory(lastDirectory);
        }
        else
        {
            // default to ELS home
            fc.setCurrentDirectory(new File(context.cfg.getWorkingDirectory()));
        }

        fc.setDialogType(JFileChooser.SAVE_DIALOG);

        while (true)
        {
            int selection = fc.showOpenDialog((directoryPicker == null) ? mf : directoryPicker.pane);
            if (selection == JFileChooser.APPROVE_OPTION)
            {
                file = fc.getSelectedFile();
                lastDirectory = file;

                // make path relative if possible
                path = Utils.makeRelativePath(context.cfg.getWorkingDirectory(), file.getPath());
            }
            break;
        }
        return path;
    }

    public Repository findRepo(String key)
    {
        Repository repo = null;
        if (repositories == null)
            getRepositories();
        if (repositories != null)
        {
            repo = repositories.findRepo(context, key);
        }
        return repo;
    }

    public void genericAction(ActionEvent e)
    {
        if (e.getSource().getClass().equals(JButton.class))
        {
            JButton button = (JButton) e.getSource();
            if (button.getActionCommand().toLowerCase().endsWith("filepick"))
            {
                //filePicker(button);
            }
            else
                updateOnChange(e.getSource());
        }
        else
        {
            updateOnChange(e.getSource());
        }
    }

    public void genericTextFieldFocusLost(FocusEvent e)
    {
        if (e.getOppositeComponent() instanceof JTable)
        {
            // ignore config selection changes to avoid invalid updates
        }
        else
            updateOnChange(e.getSource());
    }

    public ArrayList<LibMeta> getDeletedLibraries()
    {
        return deletedLibraries;
    }

    public String getDirectoryPath()
    {
        String path = System.getProperty("user.dir") + System.getProperty("file.separator") + "libraries";
        return path;
    }

    private ArrayList<Conflict> getJobKeyReferences(String oldKey, String newKey)
    {
        ArrayList<Conflict> conflicts = new ArrayList<>();

        for (int i = 0; i < getJobsList().size(); ++i)
        {
            Job job = (Job) getJobsList().get(i);
            for (int j = 0; j < job.getTasks().size(); ++j)
            {
                Task task = job.getTasks().get(j);
                if (task.getPublisherKey().equals(oldKey) ||
                        task.getSubscriberKey().equals(oldKey) ||
                        task.getHintsKey().equals(oldKey))
                {
                    Conflict conflict = new Conflict();
                    conflict.job = job;
                    conflict.oldName = oldKey;
                    conflict.newName = newKey;
                    conflict.taskNumber = j;
                    conflicts.add(conflict);
                }
            }
        }
        return conflicts;
    }

    public AbstractList<AbstractTool> getJobsList()
    {
        return jobsList;
    }

    public Repositories getRepositories()
    {
        repositories = null;
        try
        {
            repositories = new Repositories();
            repositories.loadList(context);
        }
        catch (Exception e)
        {
            String msg = context.cfg.gs("Z.exception") + Utils.getStackTrace(e);
            logger.error(msg);
            JOptionPane.showMessageDialog(mf, msg, displayName, JOptionPane.ERROR_MESSAGE);
        }
        return repositories;
    }

    private void initNewCard()
    {
        loading = true;
        loading = false;
    }

    private void initialize()
    {
        configItems = mf.librariesConfigItems;
        deletedLibraries = new ArrayList<LibMeta>();

        // scale the help icon
        Icon icon = mf.labelLibrariesHelp.getIcon();
        Image image = Utils.iconToImage(icon);
        Image scaled = image.getScaledInstance(30, 30, Image.SCALE_SMOOTH);
        Icon replacement = new ImageIcon(scaled);
        mf.labelLibrariesHelp.setIcon(replacement);

        // dividers
        mf.splitPaneLibs.setDividerLocation(context.preferences.getLibrariesDividerLocation());
        mf.splitPanelBiblio.setDividerLocation(context.preferences.getLibrariesBiblioDividerLocation());

        // setup the left-side list of configurations
        configModel = new ConfigModel(context, displayName, this);
        configModel.setColumnCount(2);
        configItems.setModel(configModel);

        configItems.getTableHeader().setUI(null);
        configItems.setTableHeader(null);
        mf.scrollPaneConfig.setColumnHeaderView(null);

        configItems.getColumnModel().getColumn(1).setPreferredWidth(6);
        configItems.getColumnModel().getColumn(1).setWidth(6);
        configItems.getColumnModel().getColumn(1).setMaxWidth(6);
        configItems.getColumnModel().getColumn(1).setMinWidth(6);
        configItems.getColumnModel().getColumn(1).setResizable(false);

        mf.tabbedPaneLibrarySpaces.putClientProperty("JTabbedPane.tabType", "card");

        ListSelectionModel lsm = configItems.getSelectionModel();
        lsm.addListSelectionListener(new ListSelectionListener()
        {
            @Override
            public void valueChanged(ListSelectionEvent listSelectionEvent)
            {
                if (!listSelectionEvent.getValueIsAdjusting())
                {
                    ListSelectionModel sm = (ListSelectionModel) listSelectionEvent.getSource();
                    int index = sm.getMinSelectionIndex();
                    if (index >= 0 && index != currentConfigIndex)
                    {
                        currentConfigIndex = index;
                        currentLocationIndex = 0;
                        currentLibraryIndex = 0;
                        currentSourceIndex = 0;
                        loadGeneralTab();
                    }
                }
                mf.labelStatusMiddle.setText("<html><body>&nbsp;</body></html>");
            }
        });

        // setup the right-side tab handler
        mf.tabbedPaneLibrarySpaces.addChangeListener(e -> tabbedPaneLibrarySpacesStateChanged(e));

        mf.scrollPaneGeneral.getVerticalScrollBar().setUnitIncrement(16);
        mf.scrollPaneLocations.getVerticalScrollBar().setUnitIncrement(16);
        mf.scrollPaneLocations.getVerticalScrollBar().setUnitIncrement(16);
        mf.scrollPaneBiblioLibraries.getVerticalScrollBar().setUnitIncrement(16);
        mf.scrollPaneSources.getVerticalScrollBar().setUnitIncrement(16);

        // locations tab
        locationsTableModel = new LocationsTableModel(context, null);
        ListSelectionModel llsm = mf.tableLocations.getSelectionModel();
        llsm.addListSelectionListener(new ListSelectionListener()
        {
            @Override
            public void valueChanged(ListSelectionEvent listSelectionEvent)
            {
                if (!listSelectionEvent.getValueIsAdjusting())
                {
                    ListSelectionModel sm = (ListSelectionModel) listSelectionEvent.getSource();
                    int index = sm.getMinSelectionIndex();
                    if (index >= 0 && index != currentLocationIndex)
                    {
                        currentLocationIndex = index;
                        mf.labelStatusMiddle.setText("<html><body>&nbsp;</body></html>");
                    }
                }
            }
        });
        mf.tableLocations.setModel(locationsTableModel);
        mf.tableLocations.getColumnModel().getColumn(0).setWidth(context.preferences.getLibrariesLocationColumnWidth());
        mf.tableLocations.getColumnModel().getColumn(0).setPreferredWidth(context.preferences.getLibrariesLocationColumnWidth());
        mf.tableLocations.getColumnModel().getColumn(1).setWidth(context.preferences.getLibrariesMinimumSizeColumnWidth());
        mf.tableLocations.getColumnModel().getColumn(1).setPreferredWidth(context.preferences.getLibrariesMinimumSizeColumnWidth());

        // bibliography tab
        biblioLibrariesTableModel = new BiblioLibrariesTableModel(context, this);
        biblioLibrariesTableModel.setColumnCount(2);
        biblioLibrariesTableModel.setDisplayName(displayName);
        mf.tableBiblioLibraries.setModel(biblioLibrariesTableModel);

        mf.tableBiblioLibraries.getTableHeader().setUI(null);
        mf.tableBiblioLibraries.setTableHeader(null);
        mf.scrollPaneBiblioLibraries.setColumnHeaderView(null);

        mf.tableBiblioLibraries.getColumnModel().getColumn(0).setMinWidth(10);

        mf.tableBiblioLibraries.getColumnModel().getColumn(1).setPreferredWidth(24);
        mf.tableBiblioLibraries.getColumnModel().getColumn(1).setWidth(24);
        mf.tableBiblioLibraries.getColumnModel().getColumn(1).setMaxWidth(24);
        mf.tableBiblioLibraries.getColumnModel().getColumn(1).setMinWidth(24);
        mf.tableBiblioLibraries.getColumnModel().getColumn(1).setResizable(false);
        mf.tableBiblioLibraries.getColumnModel().getColumn(1).setCellRenderer(new MatchDateCell(context));

        ListSelectionModel blsm = mf.tableBiblioLibraries.getSelectionModel();
        blsm.addListSelectionListener(new ListSelectionListener()
        {
            @Override
            public void valueChanged(ListSelectionEvent listSelectionEvent)
            {
                if (!loading && !listSelectionEvent.getValueIsAdjusting())
                {
                    ListSelectionModel sm = (ListSelectionModel) listSelectionEvent.getSource();
                    int index = sm.getMinSelectionIndex();
                    if (index >= 0 && index != currentLibraryIndex)
                    {
                        currentLibraryIndex = index;
                        currentSourceIndex = 0;
                        mf.labelStatusMiddle.setText("<html><body>&nbsp;</body></html>");
                        loadSources();
                    }
                }
            }
        });

        listSourcesModel = new DefaultListModel();
        mf.listSources.setModel(listSourcesModel);
        ListSelectionModel slsm = mf.listSources.getSelectionModel();
        slsm.addListSelectionListener(new ListSelectionListener()
        {
            @Override
            public void valueChanged(ListSelectionEvent listSelectionEvent)
            {
                if (!loading && !listSelectionEvent.getValueIsAdjusting())
                {
                    ListSelectionModel sm = (ListSelectionModel) listSelectionEvent.getSource();
                    int index = sm.getMinSelectionIndex();
                    if (index >= 0 && index != currentSourceIndex)
                    {
                        currentSourceIndex = index;
                    }
                }
            }
        });

        // Make Mode objects
        //  * library
        //  * hint server
        //  * targets
        // See Cards
        modes = new Mode[2];
        modes[0] = new Mode(context.cfg.gs("Libraries.library"), Cards.Library);
        modes[1] = new Mode(context.cfg.gs("Libraries.hint.server"), Cards.HintServer);

        // make New combobox
        comboBoxMode = new JComboBox<>();
        comboBoxMode.setModel(new DefaultComboBoxModel<>(new Mode[]{}));
        comboBoxMode.removeAllItems();
        for (Mode m : modes)
        {
            comboBoxMode.addItem(m);
        }

        numberFilter = new NumberFilter();
        setNumberFilter(mf.textFieldTimeout);

        mf.comboBoxUserType.addItem(context.cfg.gs("Navigator.user.type.basic")); // MUST be in this order; The index is used
        mf.comboBoxUserType.addItem(context.cfg.gs("Navigator.user.type.advanced"));
        mf.comboBoxUserType.addItem(context.cfg.gs("Navigator.user.type.admin"));

        if (!context.preferences.isUsersEnabled())
        {
            context.mainFrame.tabbedPaneLibrarySpaces.getComponentAt(3).setEnabled(false);
            context.mainFrame.tabbedPaneLibrarySpaces.setToolTipTextAt(3, context.cfg.gs("LibrariesUI.users.may.be.enabled.in.preferences.general"));
        }

        mf.tableGrants.getTableHeader().addMouseListener(new MouseAdapter()
        {
            @Override
            public void mouseReleased(MouseEvent e)
            {
                super.mouseReleased(e);
                context.preferences.setUserGrantsReadWidth(mf.tableGrants.getColumnModel().getColumn(1).getWidth());
                context.preferences.setUserGrantsWriteWidth(mf.tableGrants.getColumnModel().getColumn(2).getWidth());
            }
        });

        currentConfigIndex = 0;
        currentLocationIndex = 0;
        currentLibraryIndex = 0;
        currentSourceIndex = 0;

        context.mainFrame.dynamicLabel.setVisible(false);
        initializeControls();
        loadConfigurations();
        loadJobs();
        configItems.requestFocus();
    }

    private void initializeControls()
    {
        // buttons
        mf.cancelButton.addActionListener(e -> actionUndoClicked(e));
        mf.buttonCopy.addActionListener(e -> actionCopyClicked(e));
        mf.buttonDelete.addActionListener(e -> actionDeleteClicked(e));
        mf.buttonNew.addActionListener(e -> actionNewClicked(e));
        mf.saveButton.addActionListener(e -> actionOkClicked(e));
        mf.labelLibrariesHelp.addMouseListener(new MouseAdapter()
        {
            @Override
            public void mouseClicked(MouseEvent e)
            {
                actionHelpClicked(e);
            }
        });

        // === general tab ==========================================
        mf.textFieldKey.addFocusListener(new FocusAdapter()
        {
            @Override
            public void focusLost(FocusEvent e)
            {
                if (!promptingKeyChange)
                    genericTextFieldFocusLost(e);
            }
        });
        mf.textFieldKey.addActionListener(e -> genericAction(e));

        mf.buttonLibraryGenerateKey.addActionListener(e -> actionGenerateUUIDClicked(e));

        mf.textFieldHost.addActionListener(e -> genericAction(e));
        mf.textFieldHost.addFocusListener(new FocusAdapter()
        {
            @Override
            public void focusLost(FocusEvent e)
            {
                genericTextFieldFocusLost(e);
            }
        });

        mf.textFieldListen.addActionListener(e -> genericAction(e));
        mf.textFieldListen.addFocusListener(new FocusAdapter()
        {
            @Override
            public void focusLost(FocusEvent e)
            {
                genericTextFieldFocusLost(e);
            }
        });

        mf.textFieldTimeout.addActionListener(e -> genericAction(e));
        mf.textFieldTimeout.addFocusListener(new FocusAdapter()
        {
            @Override
            public void focusLost(FocusEvent e)
            {
                genericTextFieldFocusLost(e);
            }
        });

        mf.comboBoxFlavor.addActionListener(e -> genericAction(e));
        mf.checkBoxCase.addActionListener(e -> genericAction(e));

        mf.checkBoxTempDated.addActionListener(e -> genericAction(e));
        mf.textFieldTempLocation.addActionListener(e -> genericAction(e));
        mf.textFieldTempLocation.addFocusListener(new FocusAdapter()
        {
            @Override
            public void focusLost(FocusEvent e)
            {
                genericTextFieldFocusLost(e);
            }
        });
        mf.buttonLibrarySelectTempLocation.addActionListener(e -> actionSelectTempLocationClicked(e));

        mf.checkBoxTerminalAllowed.addActionListener(e -> genericAction(e));

        mf.buttonLibrariesAddIgnore.addActionListener(e -> actionIgnorePatternAdd(e));
        mf.buttonLibrariesRemoveIgnore.addActionListener(e -> actionIgnorePatternRemove(e));

        mf.textFieldEmailAddr.addActionListener(e -> genericAction(e));
        mf.textFieldEmailAddr.addFocusListener(new FocusAdapter()
        {
            @Override
            public void focusLost(FocusEvent e)
            {
                genericTextFieldFocusLost(e);
            }
        });
        mf.comboBoxFormat.addActionListener(e -> genericAction(e));
        mf.checkBoxMismatches.addActionListener(e -> genericAction(e));
        mf.checkBoxWhatsNew.addActionListener(e -> genericAction(e));
        mf.checkBoxSkipOffline.addActionListener(e -> genericAction(e));


        // locations tab ==========================================

        mf.buttonAddLocation.addActionListener(e -> actionLocationAddClicked(e));
        mf.buttonRemoveLocation.addActionListener(e -> actionLocationsRemove(e));

        // bibliography tab ==========================================

        mf.buttonAddLibrary.addActionListener(e -> actionLibraryAdd(e));
        mf.buttonRemoveLibrary.addActionListener(e -> actionLibraryRemove(e));

        mf.buttonAddSource.addActionListener(e -> actionSourcesAddClicked(e));

        TextIcon t1 = new TextIcon(mf.buttonUpSource, ">", TextIcon.Layout.HORIZONTAL);
        mf.buttonUpSource.setText("");
        RotatedIcon r1 = new RotatedIcon(t1, RotatedIcon.Rotate.UP);
        mf.buttonUpSource.setIcon(r1);
        mf.buttonUpSource.addActionListener(e -> actionSourcesUp(e));

        t1 = new TextIcon(mf.buttonDownSource, ">", TextIcon.Layout.HORIZONTAL);
        mf.buttonDownSource.setText("");
        r1 = new RotatedIcon(t1, RotatedIcon.Rotate.DOWN);
        mf.buttonDownSource.setIcon(r1);
        mf.buttonDownSource.addActionListener(e -> actionSourcesDown(e));

        mf.buttonRemoveSource.addActionListener(e -> actionSourcesRemove(e));
        mf.buttonAddMultiSource.addActionListener(e -> actionSourcesMultiClicked(e));

        // user tab ==========================================

        mf.textFieldUserName.addActionListener(e -> genericAction(e));
        mf.buttonInviteUser.addActionListener(e -> actionInviteUserClicked(e));
        mf.textFieldUserName.addFocusListener(new FocusAdapter()
        {
            @Override
            public void focusLost(FocusEvent e)
            {
                genericTextFieldFocusLost(e);
            }
        });
        mf.comboBoxUserType.addActionListener(e -> genericAction(e));
        mf.comboBoxLibraries.addActionListener(e -> genericAction(e));
        mf.buttonAddUserLibrary.addActionListener(e -> actionUserLibAddClicked(e));
        mf.buttonDeleteUserLibrary.addActionListener(e -> actionUserLibDeleteClicked(e));
        mf.buttonUpdateUserLibrary.addActionListener(e -> actionUserLibUpdateClicked(e));
        mf.buttonReadAll.addActionListener(e -> actionReadAllClicked(e));
        mf.buttonWriteAll.addActionListener(e -> actionWriteAllClicked(e));
    }

    private void loadBibliographyTab()
    {
        mf.tableBiblioLibraries.removeAll();
        biblioLibrariesTableModel.getDataVector().removeAllElements();
        biblioLibrariesTableModel.setEditable(true);
        if (!loading && currentConfigIndex >= 0 && currentConfigIndex < configModel.getRowCount())
        {
            loading = true;
            LibMeta libMeta = (LibMeta) configModel.getValueAt(currentConfigIndex, 0);
            biblioLibrariesTableModel.setLibMeta(libMeta);

            Library[] libraries = libMeta.repo.getLibraryData().libraries.bibliography;
            if (!libMeta.isDataChanged() && libraries != null && libraries.length > 0)
                Arrays.sort(libraries);

            if (libraries != null && libraries.length > 0)
            {
                for (int i = 0; i < libraries.length; ++i)
                {
                    biblioLibrariesTableModel.addRow(new Object[]{libraries[i]});
                }
            }

            biblioLibrariesTableModel.fireTableDataChanged();

            if (biblioLibrariesTableModel.getRowCount() == 0)
            {
                mf.buttonRemoveLibrary.setEnabled(false);
                mf.buttonAddSource.setEnabled(false);
                mf.buttonAddMultiSource.setEnabled(false);
                mf.buttonUpSource.setEnabled(false);
                mf.buttonDownSource.setEnabled(false);
                mf.buttonRemoveSource.setEnabled(false);
            }
            else
            {
                mf.buttonRemoveLibrary.setEnabled(true);
                mf.buttonAddSource.setEnabled(true);

                int len = libMeta.repo.getLibraryData().libraries.bibliography.length;
                if (len == 0 || currentLibraryIndex >= len)
                    currentLibraryIndex = 0;
                if (libMeta.repo.getLibraryData().libraries.bibliography.length > 1)
                    mf.buttonAddMultiSource.setEnabled(true);
                else
                    mf.buttonAddMultiSource.setEnabled(false);
                if (libMeta.repo.getLibraryData().libraries.bibliography[currentLibraryIndex].sources.length > 1)
                {
                    mf.buttonUpSource.setEnabled(true);
                    mf.buttonDownSource.setEnabled(true);
                }
                else
                {
                    mf.buttonUpSource.setEnabled(false);
                    mf.buttonDownSource.setEnabled(false);
                }
                if (libMeta.repo.getLibraryData().libraries.bibliography[currentLibraryIndex].sources.length > 0)
                    mf.buttonRemoveSource.setEnabled(true);

                mf.tableBiblioLibraries.changeSelection(currentLibraryIndex, 0, false, false);
            }

            loading = false;
            loadSources();

            if (libMeta.repo.isDynamic())
            {
                mf.buttonAddLibrary.setEnabled(false);
                mf.buttonRemoveLibrary.setEnabled(false);
                mf.buttonAddSource.setEnabled(false);
                mf.buttonAddMultiSource.setEnabled(false);
                mf.buttonUpSource.setEnabled(false);
                mf.buttonDownSource.setEnabled(false);
                mf.buttonRemoveSource.setEnabled(false);
                biblioLibrariesTableModel.setEditable(false);
            }
            else
            {
                mf.buttonAddLibrary.setEnabled(true);
            }
        }
    }

    private void loadComboBoxLibraries()
    {
        libraryMappings = new ArrayList<>();
        context.mainFrame.comboBoxLibraries.removeAllItems();
        LibrariesUI.LibMeta libMeta = (LibrariesUI.LibMeta) configModel.getValueAt(currentConfigIndex, 0);

        for (Grants grants : libMeta.repo.getUser().getResources())
        {
            Repository repo = repositories.findRepo(context, grants.getKey());
            LibraryMapping mapping = new LibraryMapping();
            mapping.key = grants.getKey();
            if (repo != null)
                mapping.name = repo.getLibraryData().libraries.description;
            else
                mapping.name = grants.getKey();
            libraryMappings.add(mapping);
        }

        if (!libraryMappings.isEmpty())
        {
            /* Sorting messes-up the mapping index
            Collections.sort(libraryMappings, new Comparator<LibraryMapping>()
            {
                @Override
                public int compare(LibraryMapping m1, LibraryMapping m2)
                {
                    return m1.name.compareToIgnoreCase(m2.name);
                }
            });
            */

            for (LibraryMapping mapping : libraryMappings)
            {
                context.mainFrame.comboBoxLibraries.addItem(mapping);
            }
        }
    }

    public void loadConfigurations()
    {
        loading = true;
        configModel.setRowCount(0);
        biblioLibrariesTableModel.setRowCount(0);

        repositories = getRepositories();
        if (repositories.getMetaList() != null)
        {
            for (RepoMeta repoMeta : repositories.getMetaList())
            {
                LibMeta libMeta = new LibMeta();
                libMeta.description = repoMeta.description;
                libMeta.key = repoMeta.key;
                libMeta.path = repoMeta.path;
                libMeta.card = Cards.Library;   // only using Library right now
                libMeta.dataHasChanged = false;

                try
                {
                    // load each repo
                    Repository repo = repositories.findRepoPath(libMeta.path);
                    if (repo != null)
                    {
                        libMeta.repo = repo;
                    }
                    else
                    {
                        libMeta.repo = new Repository(context, -1);
                        libMeta.repo.read(libMeta.path, "a", false);
                    }
                }
                catch (Exception e)
                {
                    String msg = e.getMessage() + " : " + Utils.getStackTrace(e);
                    logger.error(msg);
                    JOptionPane.showMessageDialog(mf, msg, displayName, JOptionPane.ERROR_MESSAGE);
                }

                configModel.addRow(new Object[]{libMeta});
            }
        }
        loading = false;

        if (configModel.getRowCount() == 0)
        {
            mf.buttonCopy.setEnabled(false);
            mf.buttonDelete.setEnabled(false);
            mf.saveButton.setEnabled(false);
        }
        else
        {
            currentConfigIndex = 0;
            configItems.setRowSelectionInterval(0, 0);

            loadGeneralTab();
            configItems.requestFocus();
        }
    }

    private void loadGeneralTab()
    {
        if (!loading && currentConfigIndex >= 0 && currentConfigIndex < configModel.getRowCount())
        {
            loading = true;
            LibMeta libMeta = (LibMeta) configModel.getValueAt(currentConfigIndex, 0);
            ((CardLayout) mf.generalOptions.getLayout()).show(mf.generalOptions, libMeta.card.name());

            Repository repo = libMeta.repo;
            Libraries libraries = repo.getLibraryData().libraries;
            Dimension d = mf.textFieldPath.getSize();
            mf.textFieldPath.setPreferredSize(d); // keep the field from resizing
            mf.textFieldPath.setText(repo.getJsonFilename());
            mf.textFieldKey.setText(libraries.key);
            mf.textFieldHost.setText(libraries.host);
            mf.textFieldListen.setText(libraries.listen);
            mf.textFieldTimeout.setText(Integer.toString(libraries.timeout));
            int index = libraries.flavor.toLowerCase().equals("linux") ? 0 :
                    (libraries.flavor.toLowerCase().equals("mac") ? 1 :
                            (libraries.flavor.toLowerCase().equals("windows") ? 2 : -1));
            assert (index >= 0);
            mf.comboBoxFlavor.setSelectedIndex(index);
            if (libraries.case_sensitive != null)
                mf.checkBoxCase.setSelected(libraries.case_sensitive);
            else
                mf.checkBoxCase.setSelected(false);
            if (libraries.temp_dated != null)
                mf.checkBoxTempDated.setSelected(libraries.temp_dated);
            else
                mf.checkBoxTempDated.setSelected(false);
            mf.textFieldTempLocation.setText((libraries.temp_location));
 
            if (libraries.terminal_allowed != null)
                mf.checkBoxTerminalAllowed.setSelected(libraries.terminal_allowed);
            else
                mf.checkBoxTerminalAllowed.setSelected(false);

            if (libraries.ignore_patterns != null)
            {
                ArrayList<String> ignores = new ArrayList<>();
                for (int i = 0; i < libraries.ignore_patterns.length; ++i)
                {
                    ignores.add(libraries.ignore_patterns[i]);
                }

                DefaultListModel<String> model = new DefaultListModel<String>();
                if (ignores.size() > 0)
                {
                    Collections.sort(ignores);
                    for (String element : ignores)
                    {
                        model.addElement(element);
                    }
                }
                else
                {
                    mf.listLibrariesIgnorePatterns.removeAll();
                    model.removeAllElements();
                    model.clear();
                }
                mf.listLibrariesIgnorePatterns.setModel(model);
                mf.scrollPaneLibrariesIgnorePatterns.setViewportView(mf.listLibrariesIgnorePatterns);
                mf.listLibrariesIgnorePatterns.setSelectionInterval(0, 0);

                mf.textFieldEmailAddr.setText((libraries.email));
                mf.comboBoxFormat.setSelectedItem(libraries.format);
                if (libraries.mismatches != null)
                    mf.checkBoxMismatches.setSelected(libraries.mismatches);
                else
                    mf.checkBoxMismatches.setSelected(false);
                if (libraries.whatsNew != null)
                    mf.checkBoxWhatsNew.setSelected(libraries.whatsNew);
                else
                    mf.checkBoxWhatsNew.setSelected(false);
                if (libraries.skipOffline != null)
                    mf.checkBoxSkipOffline.setSelected(libraries.skipOffline);
                else
                    mf.checkBoxSkipOffline.setSelected(true);
            }
            
            if (repo.isDynamic())
            {
                mf.buttonDelete.setEnabled(false);
                mf.dynamicLabel.setVisible(true);

                mf.textFieldKey.setEnabled(false);
                mf.buttonLibraryGenerateKey.setEnabled(false);
                mf.textFieldHost.setEnabled(false);
                mf.textFieldListen.setEnabled(false);
                mf.textFieldTimeout.setEnabled(false);
                mf.comboBoxFlavor.setEnabled(false);
                mf.checkBoxCase.setEnabled(false);
                mf.checkBoxTempDated.setEnabled(false);
                mf.textFieldTempLocation.setEnabled(false);
                mf.buttonLibrarySelectTempLocation.setEnabled(false);
                mf.checkBoxTerminalAllowed.setEnabled(false);
                mf.buttonLibrariesAddIgnore.setEnabled(false);
                mf.buttonLibrariesRemoveIgnore.setEnabled(false);
                mf.textFieldEmailAddr.setEnabled(false);
                mf.comboBoxFormat.setEnabled(false);
                mf.checkBoxMismatches.setEnabled(false);
                mf.checkBoxWhatsNew.setEnabled(false);
                mf.checkBoxSkipOffline.setEnabled(false);
            }
            else 
            {
                mf.buttonDelete.setEnabled(true);
                mf.dynamicLabel.setVisible(false);

                mf.textFieldKey.setEnabled(true);
                mf.buttonLibraryGenerateKey.setEnabled(true);
                mf.textFieldHost.setEnabled(true);
                mf.textFieldListen.setEnabled(true);
                mf.textFieldTimeout.setEnabled(true);
                mf.comboBoxFlavor.setEnabled(true);
                mf.checkBoxCase.setEnabled(true);
                mf.checkBoxTempDated.setEnabled(true);
                mf.textFieldTempLocation.setEnabled(true);
                mf.buttonLibrarySelectTempLocation.setEnabled(true);
                mf.checkBoxTerminalAllowed.setEnabled(true);
                mf.buttonLibrariesAddIgnore.setEnabled(true);
                mf.buttonLibrariesRemoveIgnore.setEnabled(true);
                mf.textFieldEmailAddr.setEnabled(true);
                mf.comboBoxFormat.setEnabled(true);
                mf.checkBoxMismatches.setEnabled(true);
                mf.checkBoxWhatsNew.setEnabled(true);
                mf.checkBoxSkipOffline.setEnabled(true);
            }
            
            loading = false;

            loadLocationsTab();

            if (mf.librariesConfigItems.isEditing())
                mf.librariesConfigItems.getCellEditor().stopCellEditing();
        }
    }

    private void loadGrants(int index)
    {
        int configIndex = configItems.getSelectedRow();
        if (configIndex >= 0 && libraryMappings != null && libraryMappings.size() > 0)
        {
            LibMeta libMeta = (LibMeta) configModel.getValueAt(configIndex, 0);
            if (index < 0)
                index = 0;
            if (libMeta.repo.getUser().getResources().size() > index)
            {
                libMeta.repo.getUser().lastGrantIndex = index;
                Grants grants = libMeta.repo.getUser().getResources().get(index);
                currentLibrary = null;
                for (LibraryMapping mapping : libraryMappings)
                {
                    if (mapping.key.equals(grants.getKey()))
                    {
                        currentLibrary = mapping;
                        break;
                    }
                }
                grantsTableModel = new GrantsTableModel(this, context, grants);
                mf.comboBoxLibraries.setSelectedItem(currentLibrary);
            }
            else
            {
                currentLibrary = null;
                grantsTableModel = new GrantsTableModel(this, context, null);
            }
        }
        else
        {
            currentLibrary = null;
            grantsTableModel = new GrantsTableModel(this, context, null);
        }
    }

    public void loadJobs()
    {
        try
        {
            // load Job tools
            if (jobsHandler == null)
                jobsHandler = new Jobs(context);
            jobsList = jobsHandler.loadAllJobs(); // creates the ArrayList
            setJobsList(jobsList);
        }
        catch (Exception e)
        {
            String msg = context.cfg.gs("Z.exception") + Utils.getStackTrace(e);
            logger.error(msg);
            JOptionPane.showMessageDialog(context.mainFrame, msg,
                    context.cfg.gs("JobsUI.title"), JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadLocationsTab()
    {
        locationsTableModel.getDataVector().removeAllElements();
        if (!loading && currentConfigIndex >= 0 && currentConfigIndex < configModel.getRowCount())
        {
            loading = true;
            LibMeta libMeta = (LibMeta) configModel.getValueAt(currentConfigIndex, 0);
            Location[] locations = libMeta.repo.getLibraryData().libraries.locations;

            if (locations.length > 0)
                Arrays.sort(locations);

            locationsTableModel.setLocations(locations);
            locationsTableModel.fireTableDataChanged();

            if (locationsTableModel.getRowCount() == 0)
            {
                mf.buttonAddLocation.setEnabled(true);
                mf.buttonRemoveLocation.setEnabled(false);
            }
            else
            {
                mf.tableLocations.changeSelection(currentLocationIndex, 0, false, false);
                mf.buttonAddLocation.setEnabled(true);
                mf.buttonRemoveLocation.setEnabled(true);
            }

            if (libMeta.repo.isDynamic())
            {
                mf.buttonAddLocation.setEnabled(false);
                mf.buttonRemoveLocation.setEnabled(false);
            }

            loading = false;
            loadBibliographyTab();
        }
    }

    private void loadSources()
    {
        mf.listSources.removeAll();
        listSourcesModel.removeAllElements();
        if (!loading && currentConfigIndex >= 0 && currentConfigIndex < configModel.getRowCount())
        {
            loading = true;
            LibMeta libMeta = (LibMeta) configModel.getValueAt(currentConfigIndex, 0);
            if (currentLibraryIndex < libMeta.repo.getLibraryData().libraries.bibliography.length)
            {
                Library lib = libMeta.repo.getLibraryData().libraries.bibliography[currentLibraryIndex];

                if (lib != null && lib.sources.length > 0)
                {
                    for (int i = 0; i < lib.sources.length; ++i)
                    {
                        listSourcesModel.addElement(lib.sources[i]);
                    }

                    if (!libMeta.repo.isDynamic())
                    {
                        mf.buttonRemoveLibrary.setEnabled(true);
                        mf.buttonAddSource.setEnabled(true);
                        if (lib.sources.length > 1)
                        {
                            mf.buttonUpSource.setEnabled(true);
                            mf.buttonDownSource.setEnabled(true);
                        }
                        else
                        {
                            mf.buttonUpSource.setEnabled(false);
                            mf.buttonDownSource.setEnabled(false);
                        }

                        mf.buttonRemoveSource.setEnabled(true);
                    }
                    if (currentSourceIndex >= 0)
                        mf.listSources.setSelectedIndex(currentSourceIndex);
                }
            }
            loading = false;
            loadUserTab();
        }
    }

    private void loadUserTab()
    {
        boolean dynamic = false;
        User user = null;

        mf.textFieldUserName.setEnabled(true);
        mf.buttonInviteUser.setEnabled(true);
        mf.comboBoxUserType.setEnabled(true);
        mf.comboBoxLibraries.setEnabled(true);
        mf.buttonAddUserLibrary.setEnabled(true);
        mf.buttonDeleteUserLibrary.setEnabled(true);
        mf.buttonUpdateUserLibrary.setEnabled(true);
        mf.tableGrants.setEnabled(true);
        mf.buttonReadAll.setEnabled(true);
        mf.buttonWriteAll.setEnabled(true);

        if (!loading && currentConfigIndex >= 0 && currentConfigIndex < configModel.getRowCount())
        {
            loading = true;
            LibMeta libMeta = (LibMeta) configModel.getValueAt(currentConfigIndex, 0);
            dynamic = libMeta.repo.isDynamic();
            user = libMeta.repo.getUser();
            if (user != null)
            {
                mf.textFieldUserName.setText(user.getName());
                mf.comboBoxUserType.setSelectedIndex(user.getType());
                loadComboBoxLibraries();
                loadGrants(libMeta.repo.getUser().lastGrantIndex);
                mf.tableGrants.setModel(grantsTableModel);
                setUserGrantsColumns();
                if (!libMeta.repo.getLibraries().email.isEmpty())
                    mf.buttonInviteUser.setEnabled(true);
                else
                    mf.buttonInviteUser.setEnabled(false);
            }
            else
            {
                user = new User(context);
                libMeta.repo.setUser(user);
                mf.textFieldUserName.setText("");
                mf.comboBoxUserType.setSelectedIndex(0);
                loadComboBoxLibraries();
                loadGrants(0);
                mf.tableGrants.setModel(grantsTableModel);
                setUserGrantsColumns();
            }
            loading = false;
        }

        if (!context.preferences.isUsersEnabled() || dynamic)
        {
            mf.textFieldUserName.setEnabled(false);
            mf.buttonInviteUser.setEnabled(false);
            mf.comboBoxUserType.setEnabled(false);
            mf.comboBoxLibraries.setEnabled(false);
            mf.buttonAddUserLibrary.setEnabled(false);
            mf.buttonDeleteUserLibrary.setEnabled(false);
            mf.buttonUpdateUserLibrary.setEnabled(false);
            mf.tableGrants.setEnabled(false);
            mf.buttonReadAll.setEnabled(false);
            mf.buttonWriteAll.setEnabled(false);
        }
    }

    public boolean mergeLibraries(String systemKey)
    {
        boolean changed = false;
        int configIndex = configItems.getSelectedRow();
        if (configIndex >= 0)
        {
            LibMeta libMeta = (LibMeta) configModel.getValueAt(configIndex, 0);

            Grants grants = libMeta.repo.getUser().findGrants(systemKey);
            if (grants == null)
                grants = new Grants(systemKey);

            Repository repo = repositories.findRepo(context, systemKey);
            if (repo == null)
            {
                // TODO  Remove missing
                return false;
            }

            // add new libraries
            Library[] bibliography = repo.getLibraryData().libraries.bibliography;
            for (Library library : bibliography)
            {
                Grant grant = grants.findGrant(library.name);
                if (grant == null)
                {
                    grant = new Grant(library.name);
                    grants.add(grant);
                    logger.debug(context.cfg.gs("LibrariesUI.added.grant.library") + repo.getLibraryData().libraries.description + ", " + library.name);
                    changed = true;
                }
            }

            // remove missing libraries
            Iterator<Grant> iter = grants.iterator();
            while (iter.hasNext())
            {
                Grant grant = iter.next();
                Library library = repo.getLibraryData().getLibrary(grant.library);
                if (library == null)
                {
                    iter.remove();
                    logger.debug(context.cfg.gs("LibrariesUI.removed.grant.library") + grant.library);
                    changed = true;
                }
            }

            grants.sort();

            if (changed)
            {
                libMeta.setDataHasChanged();
                libMeta.repo.getUser().setLibraryGrants(systemKey, grants.getGrants());
            }
        }
        return changed;
    }

    private boolean processJobKeyChanges(String oldKey, ArrayList<Conflict> conflicts)
    {
        JList<String> conflictJList = new JList<String>();

        // make list of displayable conflict names
        ArrayList<String> conflictNames = new ArrayList<>();
        for (Conflict conflict : conflicts)
        {
            conflictNames.add(conflict.toString(context));
        }
        Collections.sort(conflictNames);

        // add the Strings to the JList model
        DefaultListModel<String> dialogList = new DefaultListModel<String>();
        for (String name : conflictNames)
        {
            dialogList.addElement(name);
        }
        conflictJList.setModel(dialogList);
        conflictJList.setSelectionModel(new DisableJListSelectionModel());

        String message = MessageFormat.format(context.cfg.gs("Jobs.references.for.found.in.jobs"), oldKey);
        JScrollPane pane = new JScrollPane();
        pane.setViewportView(conflictJList);
        String question = context.cfg.gs("LibrariesUI.change.the.listed.references");
        Object[] params = {message, pane, question};

        promptingKeyChange = true;
        int opt = JOptionPane.showConfirmDialog(context.mainFrame, params, displayName, JOptionPane.OK_CANCEL_OPTION);
        if (opt == JOptionPane.YES_OPTION)
        {
            for (Conflict conflict : conflicts)
            {
                Job job = (Job) conflict.job;
                if (!conflict.newName.isEmpty()) //
                {
                    Task task = job.getTasks().get(conflict.taskNumber);
                    task.setContext(context);
                    if (task.getPublisherKey().equals(conflict.oldName))
                    {
                        task.setPublisherKey(conflict.newName);
                    }
                    if (task.getSubscriberKey().equals(conflict.oldName))
                    {
                        task.setSubscriberKey(conflict.newName);
                    }
                    if (task.getHintsKey().equals(conflict.oldName))
                    {
                        task.setHintsKey(conflict.newName);
                    }
                    job.setDataHasChanged();
                }
            }
            promptingKeyChange = false;
            return true;
        }
        promptingKeyChange = false;
        return false;
    }

    /**
     * Reload Libraries and keep current selection
     */
    public void reload()
    {
        int row = configItems.getSelectedRow();
        if (row == -1)
            row = 0;
        LibrariesUI.LibMeta sel = (LibrariesUI.LibMeta) configModel.getValueAt(row, 0);
        loadConfigurations();
        setSelectedRow(sel.repo);
    }

    private int saveConfigurations()
    {
        LibMeta libMeta = null;
        int state = 0;
        try
        {
            for (int i = 0; i < configModel.getRowCount(); ++i)
            {
                libMeta = (LibMeta) configModel.getValueAt(i, 0);

                // make sure it has a name
                if (libMeta.description == null || libMeta.description.isEmpty())
                {
                    currentConfigIndex = i;
                    configItems.setRowSelectionInterval(i, i);
                    JOptionPane.showMessageDialog(context.mainFrame, context.cfg.gs("LibrariesUI.please.assign.a.description"));
                    configItems.editCellAt(currentConfigIndex, 0);
                    configItems.changeSelection(currentConfigIndex, 0, false, false);
                    configItems.getEditorComponent().requestFocus();
                    ((JTextField) configItems.getEditorComponent()).selectAll();
                    return -1;
                }

                // make sure there is a key
                if (libMeta.key == null || libMeta.key.isEmpty())
                {
                    currentConfigIndex = i;
                    configItems.setRowSelectionInterval(i, i);
                    loadGeneralTab();
                    JOptionPane.showMessageDialog(context.mainFrame, java.text.MessageFormat.format(context.cfg.gs("LibrariesUI.please.assign.a.key"), libMeta.description));
                    context.mainFrame.textFieldKey.requestFocus();
                    return -1;
                }

                // if resources are granted make sure there is a User name
                if (context.preferences.isUsersEnabled() && libMeta.repo.getUser() != null)
                {
                    if (libMeta.repo.getUser().getResources() != null && !libMeta.repo.getUser().getResources().isEmpty() && libMeta.repo.getUser().getName().isEmpty())
                    {
                        currentConfigIndex = i;
                        configItems.setRowSelectionInterval(i, i);
                        loadUserTab();
                        JOptionPane.showMessageDialog(context.mainFrame, java.text.MessageFormat.format(context.cfg.gs("LibrariesUI.please.assign.a.name"), libMeta.description));
                        mf.textFieldUserName.requestFocus();
                        return -1;
                    }
                }
            }

            // remove any deleted tools JSON configuration file
            for (int i = 0; i < deletedLibraries.size(); ++i)
            {
                libMeta = (LibMeta) deletedLibraries.get(i);
                File file = new File(libMeta.path);
                if (file.exists())
                {
                    file.delete();
                }
                libMeta.setDataHasChanged(false);
                state = 1;
            }

            // write/update changed tool JSON configuration files
            boolean publisherChanged = false;
            boolean publisherReloaded = false;
            boolean subscriberChanged = false;
            for (int i = 0; i < configModel.getRowCount(); ++i)
            {
                libMeta = (LibMeta) configModel.getValueAt(i, 0);
                if (libMeta.isDataChanged())
                {
                    if (libMeta.repo.getJsonFilename() == null || libMeta.repo.getJsonFilename().length() == 0)
                    {
                        libMeta.repo.setJsonFilename(getDirectoryPath() + System.getProperty("file.separator") + libMeta.description + ".json");
                    }
                    Arrays.sort(libMeta.repo.getLibraryData().libraries.bibliography);
                    libMeta.repo.write();
                    state = 1;

                    if (context.publisherRepo != null && libMeta.repo.getLibraries().key.equals(context.publisherRepo.getLibraries().key))
                        publisherChanged = true;

                    if (context.subscriberRepo != null && libMeta.repo.getLibraries().key.equals(context.subscriberRepo.getLibraries().key))
                        subscriberChanged = true;
                }
                libMeta.setDataHasChanged(false);
            }

            jobsHandler.saveAllJobs(jobsList);

            // reload publisher & subscriber if publisher changed
            if (publisherChanged)
            {
                int answer = JOptionPane.showConfirmDialog(context.mainFrame,
                        MessageFormat.format(context.cfg.gs("Libraries.repo.was.changed.reload"), context.cfg.gs("Z.publisher")), displayName, JOptionPane.YES_NO_OPTION);
                if (answer == JOptionPane.YES_OPTION)
                {
                    // load & connect
                    context.publisherRepo = context.main.readRepo(context, Repository.PUBLISHER, Repository.VALIDATE);

                    if ((context.publisherUser = context.publisherRepo.login()) == null)
                        throw new MungeException(context.cfg.gs("Z.publisher.login.failed"));

                    if (context.subscriberRepo != null)
                    {
                        context.subscriberRepo = context.main.readRepo(context, Repository.SUBSCRIBER, Repository.NO_VALIDATE);
                    }

                    if (context.subscriberRepo != null && !context.cfg.isRemoteSubscriber()) // local
                    {
                        if ((context.subscriberUser = context.subscriberRepo.login(context.publisherRepo.getLibraries().key, false)) == null)
                        {
                            String msg = MessageFormat.format(context.cfg.gs("Z.login.failed.from.to"), context.publisherUser.getName(),
                                    context.publisherRepo.getLibraries().description, context.subscriberRepo.getLibraries().description);
                            JOptionPane.showMessageDialog(context.mainFrame, msg, context.cfg.getNavigatorName(), JOptionPane.ERROR_MESSAGE);
                            return -1;
                        }
                    }
                    else if (context.subscriberRepo != null) // remote
                    {
                        if (!context.navigator.reconnectRemote(context, context.publisherRepo, context.subscriberRepo, true))
                            return -1;

                        context.mainFrame.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
                        String directory = context.clientStty.getWorkingDirectoryRemote();
                        context.cfg.setWorkingDirectorySubscriber(directory);

                        context.transfer.requestLibrary();
                    }

                    // update data
                    context.navigator.displayConnection();
                    loadConfigurations();
                    if (context.publisherRepo != null)
                    {
                        context.browser.loadCollectionTree(context.mainFrame.treeCollectionOne, context.publisherRepo, false);
                        context.browser.loadSystemTree(context.mainFrame.treeSystemOne, context.publisherRepo, false);
                    }
                    if (context.subscriberRepo != null)
                    {
                        context.browser.loadCollectionTree(context.mainFrame.treeCollectionTwo, context.subscriberRepo, context.preferences.isLastSubscriberIsRemote());
                        context.browser.loadSystemTree(context.mainFrame.treeSystemTwo, context.subscriberRepo, context.preferences.isLastSubscriberIsRemote());
                        context.mainFrame.setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
                    }
                    context.navigator.setQuitTerminateVisibility();
                    context.navigator.setControls();
                    publisherReloaded = true;
                }
            }

            // reload subscriber if changed and not already reloaded
            if (subscriberChanged && !publisherReloaded)
            {
                int answer = JOptionPane.showConfirmDialog(context.mainFrame,
                        MessageFormat.format(context.cfg.gs("Libraries.repo.was.changed.reload"), context.cfg.gs("Z.subscriber")), displayName, JOptionPane.YES_NO_OPTION);
                if (answer == JOptionPane.YES_OPTION)
                {
                    // load & connect
                    if (context.subscriberRepo != null)
                    {
                        context.subscriberRepo = context.main.readRepo(context, Repository.SUBSCRIBER, Repository.NO_VALIDATE);
                    }

                    if (context.subscriberRepo != null && !context.cfg.isRemoteSubscriber()) // local
                    {
                        if ((context.subscriberUser = context.subscriberRepo.login(context.publisherRepo.getLibraries().key, false)) == null)
                        {
                            String msg = MessageFormat.format(context.cfg.gs("Z.login.failed.from.to"), context.publisherUser.getName(),
                                    context.publisherRepo.getLibraries().description, context.subscriberRepo.getLibraries().description);
                            JOptionPane.showMessageDialog(context.mainFrame, msg, context.cfg.getNavigatorName(), JOptionPane.ERROR_MESSAGE);
                            return -1;
                        }
                    }
                    else if (context.subscriberRepo != null) // remote
                    {
                        if (!context.navigator.reconnectRemote(context, context.publisherRepo, context.subscriberRepo, true))
                            return -1;

                        context.mainFrame.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
                        String directory = context.clientStty.getWorkingDirectoryRemote();
                        context.cfg.setWorkingDirectorySubscriber(directory);

                        context.transfer.requestLibrary();
                    }

                    // update data
                    context.navigator.displayConnection();
                    loadConfigurations();
                    if (context.subscriberRepo != null)
                    {
                        context.browser.loadCollectionTree(context.mainFrame.treeCollectionTwo, context.subscriberRepo, context.preferences.isLastSubscriberIsRemote());
                        context.browser.loadSystemTree(context.mainFrame.treeSystemTwo, context.subscriberRepo, context.preferences.isLastSubscriberIsRemote());
                        context.mainFrame.setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
                    }
                    context.navigator.setQuitTerminateVisibility();
                    context.navigator.setControls();
                }
            }
        }
        catch (Exception e)
        {
            context.mainFrame.setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
            String msg = context.cfg.gs("Z.exception") + " " + Utils.getStackTrace(e);
            if (context != null)
            {
                logger.error(msg);
                JOptionPane.showMessageDialog(mf, msg, displayName, JOptionPane.ERROR_MESSAGE);
            }
            else
                logger.error(msg);
        }

        if (deletedLibraries.size() > 0)
            deletedLibraries = new ArrayList<LibMeta>();

        configModel.setRowCount(0);
        biblioLibrariesTableModel.setRowCount(0);
        loadConfigurations();
        return state;
    }

    public void savePreferences()
    {
        context.preferences.setLibrariesDividerLocation(mf.splitPaneLibs.getDividerLocation());
        context.preferences.setLibrariesBiblioDividerLocation(mf.splitPanelBiblio.getDividerLocation());
    }

    public void selectLastTab()
    {
        if (lastTab == 0)
        {
            mf.generalOptions.requestFocus();
        }
        else if (lastTab == 1)
        {
            mf.locationsTab.requestFocus();
        }
        else if (lastTab == 2)
        {
            mf.bibliographyTab.requestFocus();

            if (currentConfigIndex >= 0)
                configItems.setRowSelectionInterval(currentConfigIndex, currentConfigIndex);
            if (currentLibraryIndex >= 0)
                mf.tableBiblioLibraries.setRowSelectionInterval(currentLibraryIndex, currentLibraryIndex);
            if (currentSourceIndex >= 0)
                mf.listSources.setSelectedIndex(currentSourceIndex);
        }
    }

    public void setJobsList(ArrayList<AbstractTool> jobsList)
    {
        jobsList = jobsList;
    }

    private void setNumberFilter(JTextField field)
    {
        PlainDocument pd = (PlainDocument) field.getDocument();
        pd.setDocumentFilter(numberFilter);
    }

    public void setSelectedRow(Repository repo)
    {
        for (int i = 0; i < configModel.getRowCount(); ++i)
        {
            LibMeta compare = (LibMeta) configModel.getValueAt(i, 0);
            if (compare.repo.getLibraryData().libraries.key.equals(repo.getLibraryData().libraries.key))
            {
                configItems.setRowSelectionInterval(i, i);
            }
        }
    }

    private void setUserGrantsColumns()
    {
        mf.tableGrants.getColumnModel().getColumn(1).setPreferredWidth(context.preferences.getUserGrantsReadWidth());
        mf.tableGrants.getColumnModel().getColumn(1).setWidth(context.preferences.getUserGrantsReadWidth());
        mf.tableGrants.getColumnModel().getColumn(1).setMaxWidth(128);
        mf.tableGrants.getColumnModel().getColumn(1).setMinWidth(24);
        //tableGrants.getColumnModel().getColumn(1).setResizable(false);

        mf.tableGrants.getColumnModel().getColumn(2).setPreferredWidth(context.preferences.getUserGrantsWriteWidth());
        mf.tableGrants.getColumnModel().getColumn(2).setWidth(context.preferences.getUserGrantsWriteWidth());
        mf.tableGrants.getColumnModel().getColumn(2).setMaxWidth(128);
        mf.tableGrants.getColumnModel().getColumn(2).setMinWidth(24);
        //tableGrants.getColumnModel().getColumn(2).setResizable(false);

        showUserCounts();
    }

    public void showUserCounts()
    {
        if (currentConfigIndex >= 0 && currentConfigIndex < configModel.getRowCount())
        {
            LibMeta libMeta = (LibMeta) configModel.getValueAt(currentConfigIndex, 0);
            if (libMeta != null)
            {
                int resources = 0;
                int reads = 0;
                int writes = 0;
                int size = 0;
                resources = libMeta.repo.getUser().getResources().size();
                Grants grants = null;
                if (currentLibrary != null)
                    grants = libMeta.repo.getUser().findGrants(currentLibrary.key);
                if (grants != null)
                {
                    size = grants.size();
                    for (Grant grant : grants.getGrants())
                    {
                        if (grant.read)
                            ++reads;
                        if (grant.write)
                            ++writes;
                    }
                }
                mf.labelUserCounts.setText(MessageFormat.format(context.cfg.gs("LibrariesUI.libraries.read.write"), resources, size, reads, writes));
            }
        }
    }

    public void tabbedPaneLibrarySpacesStateChanged(ChangeEvent changeEvent)
    {
        mf.labelStatusMiddle.setText(context.cfg.gs(""));
        lastTab = mf.tabbedPaneLibrarySpaces.getSelectedIndex();

        loadGeneralTab();
        if (lastTab == 0)
        {
            mf.generalOptions.requestFocus();
            mf.textFieldKey.select(0, 0); // fixes odd problem of the field being highlighted when it's not selected
        }
        else if (lastTab == 1)
        {
            mf.locationsTab.requestFocus();
        }
        else if (lastTab == 2)
        {
            mf.bibliographyTab.requestFocus();
        }
        else if (lastTab == 3)
        {
            mf.userTab.requestFocus();;
        }
        mf.labelStatusMiddle.setText("<html><body>&nbsp;</body></html>");
    }

    private void updateOnChange(Object source)
    {
        String name = null;
        if (source != null && !loading)
        {
            currentConfigIndex = configItems.getSelectedRow();
            if (currentConfigIndex >= 0)
            {
                LibMeta libMeta = (LibMeta) configModel.getValueAt(currentConfigIndex, 0);
                if (source instanceof JTextField)
                {
                    String current = null;
                    JTextField tf = (JTextField) source;
                    name = tf.getName();
                    switch (name.toLowerCase())
                    {
                        case "key":
                            current = libMeta.key;
                            if (!tf.getText().isEmpty() && !current.isEmpty() && !tf.getText().equals(current))
                            {
                                ArrayList<Conflict> conflicts = getJobKeyReferences(libMeta.key, tf.getText());
                                if (!conflicts.isEmpty())
                                {
                                    if (!processJobKeyChanges(libMeta.key, conflicts))
                                    {
                                        tf.setText(libMeta.key); // restore old value
                                        libMeta.setDataHasChanged(false);
                                        configModel.fireTableRowsUpdated(currentConfigIndex, currentConfigIndex);
                                        return;
                                    }
                                }
                            }

                            libMeta.key = tf.getText();
                            libMeta.repo.getLibraryData().libraries.key = tf.getText();
                            break;
                        case "host":
                            current = libMeta.repo.getLibraryData().libraries.host;
                            libMeta.repo.getLibraryData().libraries.host = tf.getText();
                            break;
                        case "listen":
                            current = libMeta.repo.getLibraryData().libraries.listen;
                            libMeta.repo.getLibraryData().libraries.listen = tf.getText();
                            break;
                        case "timeout":
                            current = Integer.toString(libMeta.repo.getLibraryData().libraries.timeout);
                            libMeta.repo.getLibraryData().libraries.timeout = Integer.valueOf(tf.getText());
                            break;
                        case "templocation":
                            current = libMeta.repo.getLibraryData().libraries.temp_location;
                            libMeta.repo.getLibraryData().libraries.temp_location = tf.getText();
                            break;
                        case "email":
                            current = libMeta.repo.getLibraryData().libraries.email;
                            libMeta.repo.getLibraryData().libraries.email = tf.getText();
                            break;
                        case "username":
                            current = libMeta.repo.getUser().getName();
                            libMeta.repo.getUser().setName(tf.getText());
                            break;
                    }
                    if (tf != null && current != null && !current.equals(tf.getText()))
                    {
                        libMeta.setDataHasChanged();
                        configModel.fireTableRowsUpdated(currentConfigIndex, currentConfigIndex);
                    }
                }
                else if (source instanceof JCheckBox)
                {
                    boolean state = false;
                    JCheckBox cb = (JCheckBox) source;
                    name = cb.getName();
                    switch (name.toLowerCase())
                    {
                        case "case":
                            state = libMeta.repo.getLibraryData().libraries.case_sensitive;
                            libMeta.repo.getLibraryData().libraries.case_sensitive = cb.isSelected();
                            break;
                        case "tempdated":
                            state = libMeta.repo.getLibraryData().libraries.temp_dated;
                            libMeta.repo.getLibraryData().libraries.temp_dated = cb.isSelected();
                            break;
                        case "terminalallowed":
                            state = libMeta.repo.getLibraryData().libraries.terminal_allowed;
                            libMeta.repo.getLibraryData().libraries.terminal_allowed = cb.isSelected();
                            break;
                        case "mismatches":
                            state = libMeta.repo.getLibraryData().libraries.mismatches;
                            libMeta.repo.getLibraryData().libraries.mismatches = cb.isSelected();
                            break;
                        case "whatsnew":
                            state = libMeta.repo.getLibraryData().libraries.whatsNew;
                            libMeta.repo.getLibraryData().libraries.whatsNew = cb.isSelected();
                            break;
                        case "skipoffline":
                            state = libMeta.repo.getLibraryData().libraries.skipOffline;
                            libMeta.repo.getLibraryData().libraries.skipOffline = cb.isSelected();
                            break;
                    }
                    if (state != cb.isSelected())
                    {
                        libMeta.setDataHasChanged();
                        configModel.fireTableRowsUpdated(currentConfigIndex, currentConfigIndex);
                    }
                }
                else if (source instanceof JComboBox)
                {
                    JComboBox combo = (JComboBox) source;
                    name = combo.getName();
                    int current = -1;
                    int index = combo.getSelectedIndex();
                    String value = "";
                    switch (name.toLowerCase())
                    {
                        case "flavor":
                            current = libMeta.repo.getLibraryData().libraries.flavor.toLowerCase().equals("linux") ? 0 :
                                    (libMeta.repo.getLibraryData().libraries.flavor.toLowerCase().equals("mac") ? 1 : 2);
                            libMeta.repo.getLibraryData().libraries.flavor = (String) combo.getSelectedItem();
                            break;
                        case "format":
                            current = libMeta.repo.getLibraryData().libraries.format.toLowerCase().equals("html") ? 0 : 1;
                            libMeta.repo.getLibraryData().libraries.format = (String) combo.getSelectedItem();
                            break;
                        case "usertype":
                            current = libMeta.repo.getUser().getType();
                            libMeta.repo.getUser().setType(index);
                            break;
                        case "userlibraries":
                            loadGrants(index);
                            mf.tableGrants.setModel(grantsTableModel);
                            setUserGrantsColumns();
                            current = index; // not a change event
                            break;
                    }
                    if (index != current)
                    {
                        libMeta.setDataHasChanged();
                        configModel.fireTableRowsUpdated(currentConfigIndex, currentConfigIndex);
                    }
                }
            }
        }
    }

    // ================================================================================================================

    public class LibMeta extends RepoMeta
    {
        public boolean dataHasChanged = false;
        public Repository repo;
        Cards card;

        @Override
        public LibMeta clone()
        {
            LibMeta libMeta = new LibMeta();
            libMeta.description = this.description;
            libMeta.key = this.key;
            libMeta.path = this.path;
            //
            libMeta.card = this.card;
            libMeta.dataHasChanged = true;
            libMeta.repo = this.repo.cloneNoItems();
            return libMeta;
        }

        public boolean isDataChanged()
        {
            return dataHasChanged;
        }

        public void setDataHasChanged(boolean sense)
        {
            dataHasChanged = sense;
        }

        public void setDataHasChanged()
        {
            dataHasChanged = true;
        }
    }

    // ================================================================================================================

    private class LibraryMapping
    {
        String key;
        String name;

        public String toString()
        {
            return name;
        }
    }

    // ================================================================================================================

    private class Mode
    {
        public Cards card;
        public String description;

        public Mode(String description, Cards card)
        {
            this.description = description;
            this.card = card;
        }

        @Override
        public String toString()
        {
            return description;
        }
    }

    // ================================================================================================================

}
