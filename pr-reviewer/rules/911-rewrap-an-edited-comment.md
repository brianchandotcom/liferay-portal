# 911: Rewrap an Edited Comment

When a change adds, removes, or replaces words in a comment that spans several lines, rewrap the whole comment so that each line holds as many words as fit within 80 columns, counting a tab as 4 columns, before it breaks to the next line. Only the last line of a comment may be short.

**Rationale:** Every comment in the codebase is filled to the same width, so its line breaks carry no meaning. A comment whose first line was shortened by an edit and never rewrapped shows exactly where the edit happened, and the ragged shape makes the reader stop to wonder whether the break is deliberate.

A violation is a comment touched by the diff, or a comment whose neighboring line the diff edited, in which a line other than the last could take the first word of the next line without exceeding 80 columns. Do not flag a comment the diff leaves untouched, a break before a list item, a code sample, a URL, or another token that cannot be split, and do not flag a line that exceeds 80 columns only because a single word cannot be broken.

**Example:** pull request https://github.com/brianchandotcom/liferay-portal/pull/189936 removed two words from the first line of a comment and left the second line as it was, so the first line ended far short of the limit while the second line still held words that fit on the first.

```diff
-		// Read foo, bar and baz to make them
-		// available to the qux handlers through the context
+		// Read bar and baz to make them available to the qux handlers through
+		// the context
```