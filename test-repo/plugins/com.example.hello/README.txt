Hello Example
=============

A tiny fixture plugin used to exercise the Ghidra Plugin Manager end to end.

What this shows off:

  - Manifest-level metadata (author, license, homepage)
  - Multi-version manifest resolution (1.0.0 and 1.1.0)
  - SHA-256 verification of downloaded artifacts
  - Optional readme rendering in the details pane (this file)

It does not actually add any functionality to Ghidra. The zip contains a
single text file, so if Ghidra tries to load it as an extension it will
be skipped as invalid. That is fine for testing the manager itself.
