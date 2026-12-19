package io.github.stableboy1.cookbook.ui.components

import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActionScope
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.viewinterop.HtmlElementView
import kotlinx.browser.document
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.Event
import org.w3c.dom.events.KeyboardEvent

/*
 * Why this exists: Compose draws everything on a canvas and types through a hidden text box that
 * it creates, moves and replaces itself. iOS Safari only opens the keyboard when a text box gets
 * focus inside a real tap, and only keeps it open while that same box stays focused, so the
 * hidden box kept losing the keyboard (builds 99 to 122). Here every text field is a real
 * <input>/<textarea> that stays put for as long as the field is on screen. Compose still draws
 * the border, label, placeholder and icons around it.
 */

private fun cssColor(c: Color): String =
    "rgba(${(c.red * 255).toInt()},${(c.green * 255).toInt()},${(c.blue * 255).toInt()},${c.alpha})"

private fun inputValue(el: HTMLElement): String = js("el.value")
private fun setInputValue(el: HTMLElement, v: String): Unit = js("{ el.value = v; }")
private fun activeIs(el: HTMLElement): Boolean = js("document.activeElement === el")
private fun focusEl(el: HTMLElement): Unit = js("el.focus({ preventScroll: true })")
private fun isComposing(e: Event): Boolean = js("!!(e.isComposing || e.keyCode === 229)")
private fun relatedIsField(e: Event): Boolean = js("!!(e.relatedTarget && e.relatedTarget.dataset && e.relatedTarget.dataset.cookbookField)")
private fun later(ms: Int, f: () -> Unit): Unit = js("{ setTimeout(f, ms); }")
private fun touchThrough(el: HTMLElement, through: Boolean): Unit = js("""{
    const v = through ? 'none' : 'auto';
    el.style.pointerEvents = v;
    if (el.parentElement) el.parentElement.style.pointerEvents = v;
}""")
/**
 * Focus from the app (keyboard Next, a new step): a box that was just added or is scrolling into view
 * can't take focus yet, so try again each frame for up to a second. Meanwhile the previous box keeps it.
 */
private fun focusSoon(el: HTMLElement): Unit = js("""{
    const g = globalThis.cookbookFocus || (globalThis.cookbookFocus = { pending: 0 });
    let tries = 0;
    g.pending++;
    const go = () => {
        if (el.isConnected) el.focus({ preventScroll: true });
        if (document.activeElement === el || !el.isConnected || ++tries > 60) {
            g.pending--;
            if (document.activeElement !== el) {
                const a = document.activeElement;
                if (g.pending === 0 && a && a.dataset && a.dataset.cookbookField && a.dataset.appFocused !== '1') a.blur();
            }
        } else requestAnimationFrame(go);
    };
    go();
}""")
private fun focusPending(): Boolean = js("!!(globalThis.cookbookFocus && globalThis.cookbookFocus.pending > 0)")
private fun markPressed(el: HTMLElement): Unit = js("{ el.dataset.pressAt = String(Date.now()); }")
private fun setDisabled(el: HTMLElement, d: Boolean): Unit = js("{ el.disabled = d; }")

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal actual fun PlatformOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    textStyle: TextStyle,
    label: @Composable (() -> Unit)?,
    placeholder: @Composable (() -> Unit)?,
    leadingIcon: @Composable (() -> Unit)?,
    prefix: @Composable (() -> Unit)?,
    trailingIcon: @Composable (() -> Unit)?,
    supportingText: @Composable (() -> Unit)?,
    isError: Boolean,
    visualTransformation: VisualTransformation,
    keyboardOptions: KeyboardOptions,
    keyboardActions: KeyboardActions,
    singleLine: Boolean,
    maxLines: Int,
    minLines: Int,
    shape: Shape,
    colors: TextFieldColors,
) {
    val interaction = remember { MutableInteractionSource() }
    val focusManager = LocalFocusManager.current
    val ownFocus = remember { FocusRequester() }
    val style = LocalTextStyle.current.merge(textStyle)
    val textColor = when {
        style.color.isSpecified -> style.color
        !enabled -> colors.disabledTextColor
        isError -> colors.errorTextColor
        else -> colors.focusedTextColor
    }
    val caret = if (isError) colors.errorCursorColor else colors.cursorColor
    // The browser text box keeps its own text; these keep the event handlers current.
    val currentValue by rememberUpdatedState(value)
    val change by rememberUpdatedState(onValueChange)
    val actions by rememberUpdatedState(keyboardActions)
    val imeAction = keyboardOptions.imeAction
    var element by remember { mutableStateOf<HTMLElement?>(null) }
    var composeFocused by remember { mutableStateOf(false) }
    // Counts keystrokes, to undo a change the screen refused (letters in "Servings") once typing pauses.
    val typed = remember { intArrayOf(0) }

    val actionScope = remember(focusManager) {
        object : KeyboardActionScope {
            override fun defaultKeyboardAction(imeAction: ImeAction) {
                when (imeAction) {
                    ImeAction.Next -> focusManager.moveFocus(FocusDirection.Next)
                    ImeAction.Previous -> focusManager.moveFocus(FocusDirection.Previous)
                    else -> focusManager.clearFocus()
                }
            }
        }
    }
    fun runAction(action: ImeAction) {
        val a = actions
        val handler = when (action) {
            ImeAction.Next -> a.onNext
            ImeAction.Previous -> a.onPrevious
            ImeAction.Go -> a.onGo
            ImeAction.Search -> a.onSearch
            ImeAction.Send -> a.onSend
            else -> a.onDone
        }
        if (handler != null) handler(actionScope) else actionScope.defaultKeyboardAction(action)
    }

    val fontPx = (if (style.fontSize.isSpecified) style.fontSize.value else 16f)
    val linePx = if (style.lineHeight.isSpecified) style.lineHeight.value else fontPx * 1.5f
    val weight = (style.fontWeight ?: FontWeight.Normal).weight
    val password = visualTransformation != VisualTransformation.None

    Box(
        modifier
            .defaultMinSize(OutlinedTextFieldDefaults.MinWidth, OutlinedTextFieldDefaults.MinHeight)
            .focusRequester(ownFocus)
            .onFocusChanged { state ->
                composeFocused = state.isFocused
                val el = element ?: return@onFocusChanged
                el.setAttribute("data-app-focused", if (state.isFocused) "1" else "0")
                if (state.isFocused && !activeIs(el)) focusSoon(el)
                // Focus went elsewhere: let go a moment later, so when another text box takes over the
                // keyboard passes straight to it instead of closing and reopening (iOS won't reopen it).
                if (!state.isFocused) later(0) { if (!composeFocused && activeIs(el) && !focusPending()) el.blur() }
            }
            .focusable(enabled, interaction)
            // Tells cookbook-web.js this field was pressed (not a dialog on top of it), so it may focus
            // the browser box when the finger lifts.
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val e = awaitPointerEvent(PointerEventPass.Initial)
                        if (e.type == PointerEventType.Press) element?.let { markPressed(it) }
                    }
                }
            }
    ) {
        OutlinedTextFieldDefaults.DecorationBox(
            value = value,
            innerTextField = {
                Box {
                    // The app draws the text itself while the field isn't being typed in, so a dialog or
                    // sheet on top covers it (the browser box always sits above the app's drawing).
                    // It also gives the box its height (lines grow as you type).
                    val shown = if (password) "\u2022".repeat(value.length) else value
                    Text(
                        text = if (shown.isEmpty() || shown.endsWith('\n')) "$shown " else shown,
                        style = style.copy(color = if (composeFocused) Color.Transparent else textColor),
                        minLines = minLines,
                        maxLines = if (singleLine) 1 else maxLines,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    HtmlElementView(
                        factory = {
                            val el = document.createElement(if (singleLine) "input" else "textarea") as HTMLElement
                            el.setAttribute("data-cookbook-field", "1")
                            val s = el.style
                            s.setProperty("box-sizing", "border-box")
                            s.setProperty("width", "100%")
                            s.setProperty("height", "100%")
                            s.setProperty("margin", "0")
                            s.setProperty("padding", "0")
                            s.setProperty("border", "none")
                            s.setProperty("outline", "none")
                            s.setProperty("background", "transparent")
                            s.setProperty("resize", "none")
                            s.setProperty("overflow", "hidden")
                            s.setProperty("-webkit-appearance", "none")
                            s.setProperty("-webkit-tap-highlight-color", "transparent")
                            // Until it has focus the box lets touches through, so a swipe that starts on a
                            // field still scrolls the screen. cookbook-web.js focuses it on a tap, inside
                            // the touch itself, which is what makes iOS open the keyboard.
                            s.setProperty("pointer-events", "none")
                            s.setProperty("font-family", "CookbookSans, -apple-system, system-ui, sans-serif")
                            el.addEventListener("input", {
                                val seq = ++typed[0]
                                change(inputValue(el))
                                later(150) { if (typed[0] == seq && inputValue(el) != currentValue) setInputValue(el, currentValue) }
                            })
                            el.addEventListener("keydown", { e ->
                                val k = e as KeyboardEvent
                                if (k.key != "Enter" || isComposing(e) || k.shiftKey) return@addEventListener
                                val acts = singleLine || imeAction != ImeAction.Default && imeAction != ImeAction.None
                                if (!acts) return@addEventListener
                                e.preventDefault()
                                runAction(if (imeAction == ImeAction.Default) ImeAction.Done else imeAction)
                            })
                            el.addEventListener("focus", {
                                touchThrough(el, false)
                                if (!composeFocused) runCatching { ownFocus.requestFocus() }
                            })
                            el.addEventListener("blur", { e ->
                                touchThrough(el, true)
                                // Keyboard closed or tapped elsewhere: let the app know, unless the
                                // focus went straight to another field (that one takes over).
                                if (composeFocused && !relatedIsField(e)) focusManager.clearFocus()
                            })
                            el.setAttribute("data-app-focused", if (composeFocused) "1" else "0")
                            element = el
                            el
                        },
                        modifier = Modifier.matchParentSize(),
                        update = { el ->
                            // Runs after each recomposition: a new value from the app (not from typing) is shown.
                            if (inputValue(el) != value) setInputValue(el, value)
                            val s = el.style
                            s.setProperty("font-size", "${fontPx}px")
                            s.setProperty("line-height", "${linePx}px")
                            s.setProperty("font-weight", "$weight")
                            s.setProperty("color", cssColor(if (composeFocused) textColor else Color.Transparent))
                            s.setProperty("caret-color", cssColor(caret))
                            s.setProperty("overflow-y", if (!singleLine && maxLines != Int.MAX_VALUE) "auto" else "hidden")
                            setDisabled(el, !enabled)
                            touchThrough(el, !activeIs(el))
                            if (singleLine) el.setAttribute("type", when {
                                password -> "password"
                                keyboardOptions.keyboardType == KeyboardType.Email -> "email"
                                else -> "text"
                            })
                            el.setAttribute("inputmode", when (keyboardOptions.keyboardType) {
                                KeyboardType.Number, KeyboardType.NumberPassword -> "numeric"
                                KeyboardType.Decimal -> "decimal"
                                KeyboardType.Phone -> "tel"
                                KeyboardType.Email -> "email"
                                KeyboardType.Uri -> "url"
                                else -> "text"
                            })
                            el.setAttribute("autocapitalize", when (keyboardOptions.capitalization) {
                                KeyboardCapitalization.Sentences -> "sentences"
                                KeyboardCapitalization.Words -> "words"
                                KeyboardCapitalization.Characters -> "characters"
                                else -> "off"
                            })
                            val plain = password || keyboardOptions.keyboardType in
                                setOf(KeyboardType.Email, KeyboardType.Uri, KeyboardType.Password)
                            el.setAttribute("autocorrect", if (plain) "off" else "on")
                            el.setAttribute("spellcheck", if (plain) "false" else "true")
                            if (password) el.setAttribute("autocomplete", "current-password")
                            when (imeAction) {
                                ImeAction.Next -> "next"
                                ImeAction.Done -> "done"
                                ImeAction.Search -> "search"
                                ImeAction.Send -> "send"
                                ImeAction.Go -> "go"
                                ImeAction.Previous -> "previous"
                                else -> if (singleLine) "done" else null
                            }?.let { el.setAttribute("enterkeyhint", it) } ?: el.removeAttribute("enterkeyhint")
                        },
                        onRelease = { el -> if (element === el) element = null },
                    )
                    // Compose ignores touches over a browser element (it expects the element to take
                    // them). This empty layer on top claims them for the app, so a swipe that starts
                    // on a field scrolls the screen; the tap itself is handled in cookbook-web.js.
                    Box(Modifier.matchParentSize().pointerInput(Unit) {
                        awaitPointerEventScope { while (true) awaitPointerEvent() }
                    })
                }
            },
            enabled = enabled,
            singleLine = singleLine,
            visualTransformation = VisualTransformation.None,
            interactionSource = interaction,
            isError = isError,
            label = label,
            placeholder = placeholder,
            leadingIcon = leadingIcon,
            prefix = prefix,
            trailingIcon = trailingIcon,
            supportingText = supportingText,
            colors = colors,
            container = {
                OutlinedTextFieldDefaults.Container(
                    enabled = enabled,
                    isError = isError,
                    interactionSource = interaction,
                    colors = colors,
                    shape = shape,
                )
            },
        )
    }
    // A field that appears already focused (Compose moved focus here before the box existed).
    DisposableEffect(element) {
        val el = element
        if (el != null && composeFocused && !activeIs(el)) focusSoon(el)
        onDispose { }
    }
}

