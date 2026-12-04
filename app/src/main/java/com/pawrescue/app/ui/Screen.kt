package com.pawrescue.app.ui

import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.annotation.StringRes
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.*
import androidx.lifecycle.*
import androidx.viewbinding.ViewBinding
import coil.load
import com.google.firebase.auth.*
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.storage.FirebaseStorage
import com.pawrescue.app.R
import com.pawrescue.app.data.model.*
import com.pawrescue.app.data.repository.InputProblem
import com.pawrescue.app.databinding.ShellBinding
import com.pawrescue.app.viewmodel.*
import java.text.DateFormat
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

abstract class Screen<B : ViewBinding>(
    private val inflate: (LayoutInflater, ViewGroup?, Boolean) -> B,
    @StringRes private val title: Int = 0,
) : Fragment() {
    private var viewBinding: B? = null
    protected val b: B
        get() = requireNotNull(viewBinding)

    protected val host
        get() = requireActivity() as MainActivity

    protected val session: SessionViewModel by activityViewModels()
    protected val action: ActionViewModel by viewModels()
    protected val repo
        get() = session.repository

    protected val user
        get() = requireNotNull(session.profile)

    override fun onCreateView(inflater: LayoutInflater, parent: ViewGroup?, state: Bundle?): View {
        val shell = ShellBinding.inflate(inflater, parent, false)
        viewBinding = inflate(inflater, shell.content, true)
        shell.toolbar.isVisible = title != 0
        if (title != 0) shell.toolbar.setTitle(title)
        shell.toolbar.setNavigationOnClickListener { host.back() }
        return shell.root
    }

    protected fun toolbarTitle(@StringRes title: Int) {
        requireView()
            .findViewById<com.google.android.material.appbar.MaterialToolbar>(R.id.toolbar)
            .setTitle(title)
    }

    override fun onDestroyView() {
        viewBinding = null
        super.onDestroyView()
    }

    protected fun <T> watch(flow: Flow<T>, render: (T) -> Unit) {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) { flow.collect(render) }
        }
    }

    protected fun actions(
        progress: ProgressBar,
        state: TextView,
        controls: List<View> = emptyList(),
        success: () -> Unit = {},
    ) {
        watch(action.state) {
            val busy = it == Action.Busy
            progress.isVisible = busy
            controls.forEach { control -> control.isEnabled = !busy }
            when (it) {
                Action.Busy -> state.setText(R.string.work_pending)
                is Action.Failed -> state.text = explain(it.error)
                is Action.Success -> {
                    state.text = ""
                    if (it.message != 0) toast(it.message)
                    action.consume()
                    success()
                }
                Action.Idle -> Unit
            }
        }
    }

    protected fun <T> data(
        load: Load<List<T>>,
        progress: ProgressBar,
        state: TextView,
        @StringRes empty: Int,
        show: (List<T>) -> Unit,
    ) {
        progress.isVisible = load == Load.Loading
        state.setOnClickListener(null)
        when (load) {
            Load.Loading -> state.setText(R.string.loading)
            is Load.Failure -> {
                retryableState(state, load.error)
            }
            is Load.Data -> {
                state.text = if (load.value.isEmpty()) getString(empty) else ""
                show(load.value)
            }
        }
    }

    protected fun retryableState(state: TextView, error: Throwable) {
        state.text = explain(error) + "  ·  " + getString(R.string.retry)
        state.setOnClickListener { session.refresh() }
    }

    protected fun toast(@StringRes msg: Int) =
        Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show()

    protected fun explain(error: Throwable): String {
        val causes = generateSequence(error) { it.cause }.take(8).toList()
        causes.filterIsInstance<InputProblem>().firstOrNull()?.let {
            return getString(it.messageRes)
        }
        return when {
            causes.any { it is FirebaseAuthUserCollisionException } ->
                getString(R.string.email_taken)
            causes.any {
                it is FirebaseAuthInvalidCredentialsException ||
                    it is FirebaseAuthInvalidUserException
            } -> getString(R.string.auth_invalid)
            causes.any {
                it is com.google.firebase.FirebaseNetworkException ||
                    it is FirebaseFirestoreException &&
                        it.code == FirebaseFirestoreException.Code.UNAVAILABLE
            } -> getString(R.string.network_error)
            causes.any {
                it is FirebaseFirestoreException &&
                    it.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
            } -> getString(R.string.permission_error)
            else -> getString(R.string.operation_error, error.localizedMessage.orEmpty().take(180))
        }
    }
}

fun <F : Fragment> F.args(vararg values: Pair<String, Any?>): F = apply {
    arguments = bundleOf(*values)
}

fun EditText.value() = text.toString().trim()

fun Spinner.choices(values: List<String>) {
    adapter =
        ArrayAdapter(context, android.R.layout.simple_spinner_item, values).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
}

fun Spinner.onSelection(change: () -> Unit) {
    onItemSelectedListener =
        object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) = change()

            override fun onNothingSelected(p: AdapterView<*>?) = Unit
        }
}

fun android.content.Context.date(stamp: com.google.firebase.Timestamp?) =
    stamp?.toDate()?.let {
        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(it)
    } ?: getString(R.string.unknown_time)

fun Report.title(c: android.content.Context) =
    animalName.ifBlank { c.getString(R.string.title_report, animalType, condition) }

fun TextView.badge(value: String) {
    text = value
    val color =
        listOf(R.color.waiting, R.color.verified, R.color.processing, R.color.finished)[
            Status.order.indexOf(value).coerceIn(0, 3)]
    background =
        GradientDrawable().apply {
            cornerRadius = 30 * resources.displayMetrics.density
            setColor(context.getColor(color))
        }
    setTextColor(context.getColor(R.color.brown))
    setPadding(12, 3, 12, 3)
}

fun ImageView.cloudPhoto(path: String, owner: LifecycleOwner) {
    val token = Any()
    tag = token
    load(R.drawable.ic_paw)
    if (path.isBlank()) return
    owner.lifecycleScope.launch {
        val url = when {
            path.startsWith("report_photos/") || path.startsWith("care_photos/") -> runCatching {
                val snapshot = com.google.firebase.firestore.FirebaseFirestore.getInstance()
                    .document(path).get().await()
                (snapshot.get("jpeg") as? com.google.firebase.firestore.Blob)?.toBytes()
            }.getOrNull()
            path.startsWith("https://") -> path
            else -> runCatching {
                FirebaseStorage.getInstance().reference.child(path).downloadUrl.await().toString()
            }.getOrNull()
        }
        if (tag === token && url != null)
            load(url) {
                crossfade(true)
                placeholder(R.drawable.ic_paw)
                error(R.drawable.ic_paw)
            }
    }
}
