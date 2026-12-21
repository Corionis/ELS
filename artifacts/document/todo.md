
# Project To Do

## Bugs

 * Back/Forward not selecting correct item in tree

* Make Libraries a dialog again? Add as top item in File? Remove Browser & Libraries tabs??
* Email template To is wrong; With dynamic remote Subscriber because there's no User sent
    * In Tools, email, Template

 * Preferences - When changing tab position switch to Browser - If Libraries is not made a dialog
 * Preferences - Switching Users Enabled not resetting Menu or User options
   * The state of User must be updated
   * When enabled logins must be done

 * main line 1150 How can it be started without a Subscriber?

 * Add "Are you sure you want to exit?" dialog on manual exit points
   * Add Preference, Behavior option

 * Refresh from root of tree should work but it doesn't - Would require reloading repository
 * Can something like "isBeingEdited" be sensed in text fields - so tab is not needed?

 * Docs: Say "may be applied to ..." but that is a Task Origin. Say so.

 * Add password option to archive of config files during invite?
   * Have auto-generate option for password

## Work

* Test Library, New on all platforms

* TEST Nav w/ Users and Sub without - RockPlex version too old

* Test Windows Launcher and batch from installed directory

* Go through all email providers and try OAuth2 again.

* Test from a scratch install for a Publisher and separate User Subscriber - go through the setup sequence

* SCRUB internal docs. Cover dialog details but NOT how-to and concepts. Write that in te Wiki and provide links in internals.

* Update website:
    * Clarify types of downloads; Debian, Intel, etc.
    * Reword intro for SEO
    * Discuss the fact the Publisher and Subscriber can switch roles
        * And what parts of the Library file are used for each role
    * Drawings:
        * Remove Hint Server path to Subscriber
        * Add diagram explaining Host & Listen with NAT and firewall
    * Features: List Hints, Whitelist/Blacklist, email servers, templates, etc.
    * The NEW screenshots
      * For MacOS pull app away from menu bar
    * Change Linux tar button to Debian


* Update Wiki:
    * Command line -C should be defined before any file specification
    * Add Whitelist/Blacklist discussion to Communications, especially for persistent listeners
    * Add Security page to cover the optional layers
    * Add User-level security page
    * Publishers have Grants to themselves and Subscribers
    * Subscribers only access themselves

* Add the other FlatLaf themes?

* Add a RHEL VM and ELS distro?


## Meeting Points

!!! Setup custom Libraries with real names for meeting
!!! Generate Mismatches and What's New

* Start ELS with Hints and some pending

* General :: Display screen, no cursor
    * Visual changes, User:Connection, rounded edges, etc.
    * Check for Updates
    * New change indicator

* Preferences, Default Email Server, User-level security :: Display Screen, no cursor
* Browser security demo :: Display App w/ cursor
* No Subscriber System tab if Basic User

* Email Servers & OAuth2 :: Display Screen, no cursor
* New Mismatches and What's New

* User tab, Type, Resources, Grants
* Show a Library JSON file
* Login sequence and retrieving User from Subscriber

* Invite dialog
* Templates, built-ins, saved, custom & variable substitutions
* Making "us" the Subscriber in the Archive Contents dialog
* Using reduced "connection" Subscriber "us" Library file

* Libraries, New dialog and creating defaults

* DISCUSS
    * Hints and Basic (and Power?) Users
    * How to promote?


#### Thoughts
* ELS is going to need "reconnect" logic if a remote Subscriber or Hint Server connection fails, reboots, etc.


### Issues

* In-GUI execution of multiple (background) operations and managing those threads & tasks
* How to handle -p|-P libraryKey or (edited) collection options, -s|-S same problem
    * Add a check if edited Library is loaded. Prompt to reload, or just do it automatically.
* Possibly add "create directories" option to Libraries, Bibliography, Add Multiple


# Fragments

```
    Object[] opts = { localContext.cfg.gs("Z.ok") };
    JOptionPane.showOptionDialog(this, localContext.cfg.gs("EmptyDirectoryFinder.removal.of.empties.successful"),
        this.getTitle(), JOptionPane.PLAIN_MESSAGE, JOptionPane.INFORMATION_MESSAGE,
        null, opts, opts[0]);
```

Close a JComboBox during debugging to avoid desktop lock-up:
```
   combo.getUI().setPopupVisible(combo, false);
   ```

#### _-end-_
