package com.aparna.knitrowcounter.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp

/**
 * A label that's either shown as text (tap the pencil to edit) or as an inline `OutlinedTextField`
 * with a save button - the same edit-in-place pattern [ProjectListScreen]'s `ProjectRow` and
 * [RowCounterScreen]'s `CounterRow` each hand-rolled separately before this was extracted.
 *
 * @param itemKey identifies which item [label] belongs to (e.g. a project or counter id) - resets
 *   the in-progress edit buffer via `remember(itemKey)` if the underlying item changes out from
 *   under this composable (e.g. list reordering reusing the same slot).
 * @param itemDescription used to build each icon's `contentDescription` (e.g. "Delete Sweater").
 * @param onLabelClick if non-null, the label text is clickable in view mode (used by
 *   [ProjectListScreen] to open a project; [RowCounterScreen]'s counters aren't clickable).
 */
@Composable
fun EditableLabelRow(
    label: String,
    itemKey: Any,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    itemDescription: String,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = LocalTextStyle.current,
    onLabelClick: (() -> Unit)? = null,
) {
    var editing by remember { mutableStateOf(false) }
    var editedLabel by remember(itemKey) { mutableStateOf(label) }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (editing) {
            OutlinedTextField(
                value = editedLabel,
                onValueChange = { editedLabel = it },
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = {
                onRename(editedLabel)
                editing = false
            }) {
                Icon(Icons.Filled.Save, contentDescription = "Save name")
            }
        } else {
            var textModifier = Modifier.weight(1f)
            if (onLabelClick != null) textModifier = textModifier.clickable(onClick = onLabelClick)
            Text(text = label, style = textStyle, modifier = textModifier)
            IconButton(onClick = { editing = true }) {
                Icon(Icons.Filled.Edit, contentDescription = "Rename $itemDescription")
            }
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Filled.Delete, contentDescription = "Delete $itemDescription")
        }
    }
}
