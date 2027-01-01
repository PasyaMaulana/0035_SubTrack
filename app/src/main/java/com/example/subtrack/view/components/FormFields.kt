package com.example.subtrack.view.components

import androidx.annotation.StringRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import com.example.subtrack.R
import com.example.subtrack.model.dto.HasLabel
import com.example.subtrack.util.MIN_DATE
import com.example.subtrack.util.apiDateToMillis
import com.example.subtrack.util.displayDate
import com.example.subtrack.util.millisToApiDate
import com.example.subtrack.util.parseApiDate
import com.example.subtrack.util.todayDate
import java.time.LocalDate

// Teks error yang ditampilkan: pesan server didahulukan, lalu pesan lokal dari strings.xml
@Composable
private fun errorText(errorServer: String?, @StringRes errorRes: Int?): String? =
    errorServer ?: errorRes?.let { stringResource(it) }

// Teks di bawah field: error jika ada, jika tidak tampilkan petunjuk (supportingRes)
@Composable
private fun bottomText(error: String?, @StringRes supportingRes: Int?): (@Composable () -> Unit)? = when {
    error != null -> { { Text(error) } }
    supportingRes != null -> { { Text(stringResource(supportingRes)) } }
    else -> null
}

// Field teks dengan label dan error di bawahnya.
// singleLine = false untuk teks panjang seperti catatan/deskripsi.
@Composable
fun FormTextField(
    value: String,
    onValueChange: (String) -> Unit,
    @StringRes labelRes: Int,
    modifier: Modifier = Modifier,
    errorServer: String? = null,
    @StringRes errorRes: Int? = null,
    @StringRes supportingRes: Int? = null,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val error = errorText(errorServer, errorRes)
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(labelRes)) },
        isError = error != null,
        supportingText = bottomText(error, supportingRes),
        singleLine = singleLine,
        minLines = minLines,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        keyboardActions = keyboardActions,
        modifier = modifier.fillMaxWidth()
    )
}

// Field password dengan tombol tampilkan/sembunyikan
@Composable
fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    @StringRes labelRes: Int,
    modifier: Modifier = Modifier,
    errorServer: String? = null,
    @StringRes errorRes: Int? = null,
    enabled: Boolean = true,
    imeAction: ImeAction = ImeAction.Next,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    val error = errorText(errorServer, errorRes)
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(labelRes)) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = true,
        enabled = enabled,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    imageVector = if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = stringResource(
                        if (visible) R.string.cd_hide_password else R.string.cd_show_password
                    )
                )
            }
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        keyboardActions = keyboardActions,
        modifier = modifier.fillMaxWidth()
    )
}

// Field pilihan dropdown (ExposedDropdownMenuBox) untuk daftar apa pun,
// contoh daftar layanan dari API. optionText mengubah item menjadi teks tampilan.
// emptyOptionRes (opsional) menambah pilihan "kosong" di paling atas, contoh "Tanpa langganan".
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> ChoiceField(
    options: List<T>,
    selected: T?,
    onSelect: (T) -> Unit,
    @StringRes labelRes: Int,
    optionText: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    errorServer: String? = null,
    @StringRes errorRes: Int? = null,
    @StringRes supportingRes: Int? = null,
    enabled: Boolean = true,
    @StringRes emptyOptionRes: Int? = null,
    onSelectNone: () -> Unit = {}
) {
    var expanded by remember { mutableStateOf(false) }
    val error = errorText(errorServer, errorRes)
    val selectedText = when {
        selected != null -> optionText(selected)
        emptyOptionRes != null -> stringResource(emptyOptionRes)
        else -> ""
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (enabled) expanded = it },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedText,
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(labelRes)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            isError = error != null,
            supportingText = bottomText(error, supportingRes),
            singleLine = true,
            enabled = enabled,
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (emptyOptionRes != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(emptyOptionRes)) },
                    onClick = {
                        onSelectNone()
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                )
            }
            options.forEach { item ->
                DropdownMenuItem(
                    text = { Text(optionText(item)) },
                    onClick = {
                        onSelect(item)
                        expanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                )
            }
        }
    }
}

// Versi khusus enum (kategori, siklus, status): pilihan otomatis semua nilai enum,
// teks diambil dari label enum di strings.xml.
// Contoh: EnumChoiceField(terpilih = form.siklus, onSelect = viewModel::ubahSiklus, labelRes = R.string.label_cycle)
@Composable
inline fun <reified T> EnumChoiceField(
    selected: T?,
    noinline onSelect: (T) -> Unit,
    @StringRes labelRes: Int,
    modifier: Modifier = Modifier,
    errorServer: String? = null,
    @StringRes errorRes: Int? = null,
    enabled: Boolean = true,
    @StringRes emptyOptionRes: Int? = null,
    noinline onSelectNone: () -> Unit = {}
) where T : Enum<T>, T : HasLabel {
    ChoiceField(
        options = enumValues<T>().toList(),
        selected = selected,
        onSelect = onSelect,
        labelRes = labelRes,
        optionText = { stringResource(it.label) },
        modifier = modifier,
        errorServer = errorServer,
        errorRes = errorRes,
        enabled = enabled,
        emptyOptionRes = emptyOptionRes,
        onSelectNone = onSelectNone
    )
}

// Field tanggal dengan DatePicker Material 3.
// value dan onValueChange memakai format API (YYYY-MM-DD), yang tampil format Indonesia (5 Des 2026).
// allowEmpty = true menampilkan tombol hapus, contoh untuk next_billing_date yang opsional.
// minDate dan maxDate: tanggal di luar batas ini tidak bisa dipilih.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(
    value: String,
    onValueChange: (String) -> Unit,
    @StringRes labelRes: Int,
    maxDate: LocalDate,
    modifier: Modifier = Modifier,
    minDate: LocalDate = MIN_DATE,
    errorServer: String? = null,
    @StringRes errorRes: Int? = null,
    @StringRes supportingRes: Int? = null,
    enabled: Boolean = true,
    allowEmpty: Boolean = false
) {
    var dialogOpen by rememberSaveable { mutableStateOf(false) }
    val error = errorText(errorServer, errorRes)

    // Field readOnly tidak punya onClick, jadi ketukan dideteksi dari interactionSource
    val interactionSource = remember { MutableInteractionSource() }
    LaunchedEffect(interactionSource, enabled) {
        interactionSource.interactions.collect {
            if (it is PressInteraction.Release && enabled) dialogOpen = true
        }
    }

    OutlinedTextField(
        value = displayDate(value),
        onValueChange = {},
        readOnly = true,
        label = { Text(stringResource(labelRes)) },
        trailingIcon = {
            Row {
                if (allowEmpty && value.isNotEmpty()) {
                    IconButton(onClick = { onValueChange("") }, enabled = enabled) {
                        Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.cd_clear_date))
                    }
                }
                IconButton(onClick = { dialogOpen = true }, enabled = enabled) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = stringResource(R.string.cd_pick_date))
                }
            }
        },
        isError = error != null,
        supportingText = bottomText(error, supportingRes),
        singleLine = true,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier.fillMaxWidth()
    )

    if (dialogOpen) {
        // Nilai lama di luar batas tidak ikut terpilih, kalender dibuka di bulan terdekat yang boleh dipilih
        val current = parseApiDate(value)
        val state = rememberDatePickerState(
            initialSelectedDateMillis = current?.takeIf { it in minDate..maxDate }?.let { apiDateToMillis(it.toString()) },
            initialDisplayedMonthMillis = apiDateToMillis(
                (current ?: todayDate()).coerceIn(minDate, maxDate).toString()
            ),
            yearRange = minDate.year..maxDate.year,
            selectableDates = remember(minDate, maxDate) { dateRange(minDate, maxDate) }
        )
        DatePickerDialog(
            onDismissRequest = { dialogOpen = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        state.selectedDateMillis?.let { onValueChange(millisToApiDate(it)) }
                        dialogOpen = false
                    },
                    enabled = state.selectedDateMillis != null
                ) {
                    Text(stringResource(R.string.btn_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { dialogOpen = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        ) {
            DatePicker(state = state)
        }
    }
}

// Batas tanggal untuk DatePicker
@OptIn(ExperimentalMaterial3Api::class)
private fun dateRange(minDate: LocalDate, maxDate: LocalDate) = object : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long): Boolean =
        parseApiDate(millisToApiDate(utcTimeMillis))?.let { it in minDate..maxDate } == true

    override fun isSelectableYear(year: Int): Boolean = year in minDate.year..maxDate.year
}
