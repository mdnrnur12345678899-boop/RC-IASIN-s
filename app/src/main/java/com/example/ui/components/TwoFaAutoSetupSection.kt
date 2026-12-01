package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

internal enum class AutoTwoFaPhase {
    RUNNING,
    DONE,
    ERROR
}

internal data class AutoTwoFaState(
    val enabled: Boolean = true,
    val phase: AutoTwoFaPhase = AutoTwoFaPhase.RUNNING,
    val stepIndex: Int = 1,
    val statusText: String = "Opening m.facebook.com 2FA...",
    val startedAtMs: Long = System.currentTimeMillis(),
    val lastFilledCode: String = "",
    val codeFilledAtMs: Long = 0L,
    val codeSubmittedAtMs: Long = 0L,
    val fallbackSettingsTried: Boolean = false
)

@Composable
internal fun TwoFaAutoStatusStrip(
    state: AutoTwoFaState,
    hasKey: Boolean,
    onRetryAuto: () -> Unit,
    onToggleEnabled: () -> Unit
) {
    val bgColor = when (state.phase) {
        AutoTwoFaPhase.DONE -> Color(0xFF10B981).copy(alpha = 0.14f)
        AutoTwoFaPhase.ERROR -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
        AutoTwoFaPhase.RUNNING -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
    }

    val effectiveStep = when {
        state.phase == AutoTwoFaPhase.DONE -> 4
        state.lastFilledCode.length == 6 -> 3
        hasKey -> 2
        else -> state.stepIndex.coerceIn(1, 4)
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (state.phase) {
                    AutoTwoFaPhase.DONE -> Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "2FA Complete",
                        tint = Color(0xFF059669),
                        modifier = Modifier.size(18.dp)
                    )
                    AutoTwoFaPhase.ERROR -> Icon(
                        imageVector = Icons.Filled.ErrorOutline,
                        contentDescription = "2FA Error",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(18.dp)
                    )
                    AutoTwoFaPhase.RUNNING -> if (state.enabled) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Auto Paused",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = when {
                            state.phase == AutoTwoFaPhase.DONE -> "2FA Enabled & Key Saved"
                            state.phase == AutoTwoFaPhase.ERROR -> "Auto 2FA Needs Attention"
                            state.enabled -> "Auto 2FA • Step $effectiveStep/4"
                            else -> "Auto 2FA Paused"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = state.statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (state.phase == AutoTwoFaPhase.ERROR) {
                    OutlinedButton(
                        onClick = onRetryAuto,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("retry_auto_two_fa_button")
                    ) {
                        Text("Retry", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                } else if (state.phase == AutoTwoFaPhase.RUNNING) {
                    OutlinedButton(
                        onClick = onToggleEnabled,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("toggle_auto_two_fa_button")
                    ) {
                        Text(
                            text = if (state.enabled) "Pause" else "Resume",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (state.phase == AutoTwoFaPhase.RUNNING) {
                LinearProgressIndicator(
                    progress = { effectiveStep / 4f },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }
    }
}

private fun escapeJsSingleQuoted(value: String): String {
    return value
        .replace("\\", "\\\\")
        .replace("'", "\\'")
        .replace("\n", "")
        .replace("\r", "")
}

internal fun buildTwoFaAutoSetupJs(
    accountPassword: String,
    detectedSecret: String,
    totpCode: String?,
    secondsRemaining: Int,
    state: AutoTwoFaState
): String {
    val safePass = escapeJsSingleQuoted(accountPassword)
    val safeSecret = escapeJsSingleQuoted(detectedSecret)
    val safeCode = escapeJsSingleQuoted(totpCode.orEmpty())
    val nowMs = System.currentTimeMillis()
    val elapsedSinceCode = if (state.codeSubmittedAtMs > 0L) (nowMs - state.codeSubmittedAtMs) else -1L
    val elapsedSinceFill = if (state.codeFilledAtMs > 0L) (nowMs - state.codeFilledAtMs) else -1L

    return """
        (function() {
            try {
                var bridge = window.RchubAccountToolBridge;
                if (!bridge) return;
                if (document.readyState === 'loading') return;

                var href = (window.location && window.location.href) ? window.location.href : '';
                var lowerHref = href.toLowerCase();
                var vw = window.innerWidth || document.documentElement.clientWidth || 360;
                var vh = window.innerHeight || document.documentElement.clientHeight || 640;

                if (lowerHref.indexOf('/checkpoint') !== -1 || lowerHref.indexOf('/login') !== -1) {
                    bridge.reportTwoFaStage('checkpoint_error', 'this account 2fa not available');
                    return;
                }

                var bodyText = (document.body && document.body.innerText) || '';
                var htmlText = (document.documentElement && document.documentElement.innerHTML) || '';
                var bodyLower = bodyText.toLowerCase();

                // Check if 2FA is already turned on or enabled
                if (/(two-factor authentication is on|2fa is on|you['’]ve turned on two-factor|authentication app.*is on|turn off|manage.*2fa|recovery codes|backup codes)/i.test(bodyLower)) {
                    bridge.reportTwoFaStage('twofa_already_created', '2fa arlady created');
                    return;
                }

                // Check for roadblocks: WhatsApp, rate limits, unconfirmed account code screen
                if (/whatsapp|হোয়াটসঅ্যাপ|send.*whatsapp/i.test(bodyLower) ||
                    /limit|daily limit|rate limit|reached.*limit|too many requests|too many attempts|লিমিট|slow down/i.test(bodyLower) ||
                    /enter the confirmation code|confirm your account|sent via sms|we sent you a code|confirmation code/i.test(bodyLower) ||
                    /can't send|unable to send|couldn't send|page isn't available|content isn't available/i.test(bodyLower)) {
                    bridge.reportTwoFaStage('twofa_not_available', 'this account 2fa not available');
                    return;
                }

                // Detect broken/unavailable m.facebook.com 2FA URL and allow switching cleanly to /security/2fac/settings/
                if (/sorry, something went wrong/i.test(bodyLower)) {
                    bridge.reportTwoFaStage('fallback_settings', 'Switching to m.facebook.com 2FA Settings...');
                    return;
                }

                // 0. Accurate Base32 2FA Secret Key extraction (case-insensitive on explicit tags, guarded on bodyText)
                function isLikelyBase32Secret(raw) {
                    var clean = (raw || '').replace(/[^A-Za-z2-7]/g, '').toUpperCase();
                    if (clean.length < 16 || clean.length > 64) return false;
                    if (/^\d+$/.test(clean)) return false;
                    return /[2-7]/.test(clean) || clean.length >= 24;
                }

                var otpMatch = htmlText.match(/otpauth:\/\/totp\/[^"'<\s]*secret=([A-Za-z2-7]{16,64})/i);
                if (otpMatch && otpMatch[1]) {
                    bridge.reportTwoFactorSecret(otpMatch[1]);
                } else {
                    var foundKey = '';
                    // Check code/pre/monospace/readonly/ltr elements first
                    var keyContainers = document.querySelectorAll('code, pre, input[readonly], [dir="ltr"], [style*="monospace"], strong, b');
                    for (var kc = 0; kc < keyContainers.length; kc++) {
                        var kEl = keyContainers[kc];
                        var kRaw = ((kEl.value || kEl.innerText || '') + '').trim();
                        if (kRaw.length >= 16 && kRaw.length <= 90) {
                            var grp = kRaw.match(/\b(?:[A-Za-z2-7]{4}[\s\u00A0]+){3,15}[A-Za-z2-7]{2,8}\b/i)
                                || kRaw.match(/\b[A-Za-z2-7]{16,64}\b/i);
                            if (grp && isLikelyBase32Secret(grp[0])) {
                                foundKey = grp[0];
                                break;
                            }
                        }
                    }

                    // Fallback: grouped uppercase 4-char Base32 in bodyText (e.g., ABCD EFGH IJKL MNOP QRST UVWX YZ23 4567)
                    if (!foundKey) {
                        var upperGroups = bodyText.match(/\b(?:[A-Z2-7]{4}[\s\u00A0\n]+){3,15}[A-Z2-7]{2,8}\b/g) || [];
                        for (var ug = 0; ug < upperGroups.length; ug++) {
                            if (isLikelyBase32Secret(upperGroups[ug])) {
                                foundKey = upperGroups[ug];
                                break;
                            }
                        }
                    }

                    // Fallback: unbroken Base32 token containing digits 2-7
                    if (!foundKey) {
                        var solidTokens = bodyText.match(/\b[A-Za-z2-7]{16,64}\b/g) || [];
                        for (var stIdx = 0; stIdx < solidTokens.length; stIdx++) {
                            var tok = solidTokens[stIdx];
                            if (/[2-7]/.test(tok) && /[A-Za-z]/.test(tok)) {
                                foundKey = tok;
                                break;
                            }
                        }
                    }

                    if (foundKey) {
                        bridge.reportTwoFactorSecret(foundKey);
                    }
                }

                function isVisible(el) {
                    if (!el || !el.getBoundingClientRect) return false;
                    var rect = el.getBoundingClientRect();
                    if (rect.width < 6 || rect.height < 6) return false;
                    if (rect.bottom <= 0 || rect.top >= vh || rect.right <= 0 || rect.left >= vw) return false;
                    var st = window.getComputedStyle(el);
                    if (!st || st.display === 'none' || st.visibility === 'hidden' || parseFloat(st.opacity || '1') <= 0.05) {
                        return false;
                    }
                    return true;
                }

                function isEnabled(el) {
                    if (!el) return false;
                    if (el.disabled) return false;
                    if (el.getAttribute && el.getAttribute('aria-disabled') === 'true') return false;
                    return true;
                }

                function getRectCenter(el) {
                    var r = el.getBoundingClientRect();
                    return {
                        x: (r.left + r.width * 0.5) / vw,
                        y: (r.top + r.height * 0.5) / vh
                    };
                }

                function getInteractiveElements() {
                    return document.querySelectorAll('button, input[type="submit"], a, label, [role="button"], [role="radio"], [role="link"], [tabindex="0"], [aria-label]');
                }

                function setNativeInputValue(input, val) {
                    try {
                        input.focus();
                        var proto = window.HTMLInputElement && window.HTMLInputElement.prototype;
                        var setter = proto ? Object.getOwnPropertyDescriptor(proto, 'value').set : null;
                        if (setter) {
                            setter.call(input, val);
                        } else {
                            input.value = val;
                        }
                        input.dispatchEvent(new Event('input', { bubbles: true }));
                        input.dispatchEvent(new Event('change', { bubbles: true }));
                        input.dispatchEvent(new KeyboardEvent('keyup', { bubbles: true }));
                    } catch (e) {}
                }

                function findButtonByRegex(regex, maxLen) {
                    var limit = maxLen || 60;
                    var els = getInteractiveElements();
                    var best = null;
                    var bestArea = 999999999;
                    for (var i = 0; i < els.length; i++) {
                        var el = els[i];
                        if (!isVisible(el) || !isEnabled(el)) continue;
                        var label = ((el.innerText || el.value || el.getAttribute('aria-label') || '') + '').trim();
                        if (!label || label.length > limit) continue;
                        if (regex.test(label)) {
                            var r = el.getBoundingClientRect();
                            var area = r.width * r.height;
                            if (area < bestArea) {
                                bestArea = area;
                                best = el;
                            }
                        }
                    }
                    return best;
                }

                // 1. Check completion: "Two-factor authentication is on" / recovery codes
                var hasSecretNow = '$safeSecret'.length >= 16;
                var isOnBanner = /(two-factor authentication is on|2fa is on|you['’]ve turned on two-factor|authentication app.*is on|recovery codes|backup codes)/i.test(bodyLower);
                if (isOnBanner && (hasSecretNow || ${elapsedSinceCode} >= 1200)) {
                    var doneBtn = findButtonByRegex(/^(done|finish|ok|close)$/i, 30);
                    if (doneBtn && window._rc2faDoneTapped !== href) {
                        window._rc2faDoneTapped = href;
                        var dc = getRectCenter(doneBtn);
                        bridge.requestNativeTwoFaTap('twofa_done', '2FA Enabled & Key Saved!', dc.x, dc.y);
                        return;
                    }
                    bridge.reportTwoFaStage('twofa_done', '2FA Enabled & Key Saved!');
                    return;
                }

                // 2. Password re-auth prompt
                var passInputs = document.querySelectorAll('input[type="password"]');
                for (var pi = 0; pi < passInputs.length; pi++) {
                    var pIn = passInputs[pi];
                    if (!isVisible(pIn)) continue;
                    var accPass = '$safePass';
                    var passWasSet = false;
                    if (accPass && pIn.value !== accPass) {
                        setNativeInputValue(pIn, accPass);
                        passWasSet = true;
                        bridge.reportTwoFaStage('twofa_step', 'Password auto-filled — submitting...');
                    }
                    if (!passWasSet) {
                        var passBtn = findButtonByRegex(/^(continue|submit|confirm|next|log in|verify)$/i, 40);
                        if (passBtn) {
                            var pc = getRectCenter(passBtn);
                            bridge.requestNativeTwoFaTap('twofa_step', 'Confirming password...', pc.x, pc.y);
                            return;
                        }
                    }
                    return;
                }

                // 3. 6-digit Confirmation Code input (single input OR 6 single-digit inputs)
                var code6 = '$safeCode';
                var singleDigitBoxes = [];
                var codeTextInput = null;
                var allInputs = document.querySelectorAll('input');
                for (var ii = 0; ii < allInputs.length; ii++) {
                    var inp = allInputs[ii];
                    if (!isVisible(inp)) continue;
                    var itype = (inp.getAttribute('type') || 'text').toLowerCase();
                    if (itype === 'password' || itype === 'hidden' || itype === 'radio' || itype === 'checkbox' || itype === 'submit' || itype === 'search') continue;
                    var maxLen = parseInt(inp.getAttribute('maxlength') || '0', 10);
                    if (maxLen === 1) {
                        singleDigitBoxes.push(inp);
                        continue;
                    }
                    var hint = ((inp.getAttribute('placeholder') || '') + ' ' + (inp.getAttribute('aria-label') || '') + ' ' + (inp.getAttribute('name') || '') + ' ' + (inp.getAttribute('inputmode') || '')).toLowerCase();
                    if (/code|otp|digit|confirm|verify|token|auth|numeric|pin/.test(hint) || maxLen === 6 || itype === 'tel' || itype === 'number' || /enter.*code|6-digit|confirmation code|login code/i.test(bodyLower)) {
                        codeTextInput = inp;
                        break;
                    }
                }

                if ((codeTextInput || singleDigitBoxes.length >= 6) && code6.length === 6) {
                    if (${secondsRemaining} <= 3) {
                        bridge.reportTwoFaStage('twofa_step', 'Waiting for fresh 6-digit code...');
                        return;
                    }
                    var changed = false;
                    if (singleDigitBoxes.length >= 6) {
                        for (var d = 0; d < 6; d++) {
                            if (singleDigitBoxes[d].value !== code6.charAt(d)) {
                                setNativeInputValue(singleDigitBoxes[d], code6.charAt(d));
                                changed = true;
                            }
                        }
                    } else if (codeTextInput && codeTextInput.value !== code6) {
                        setNativeInputValue(codeTextInput, code6);
                        changed = true;
                    }
                    if (changed) {
                        bridge.reportTwoFaStage('code_filled', 'Generated & filled 6-digit code: ' + code6);
                        return;
                    }
                    // Give React ~300ms after filling code before tapping Next/Submit so button becomes enabled
                    if (${elapsedSinceFill} < 0 || ${elapsedSinceFill} >= 300) {
                        var verifyBtn = findButtonByRegex(/^(next|continue|submit|confirm|verify|done|turn on|save)$/i, 40);
                        if (verifyBtn) {
                            var vc = getRectCenter(verifyBtn);
                            bridge.requestNativeTwoFaTap('code_submitted', 'Verifying code ' + code6 + '...', vc.x, vc.y);
                            return;
                        }
                    }
                    return;
                }

                // 4. Secret key visible without code input yet -> click Next / Continue
                if (hasSecretNow) {
                    var nextKeyBtn = findButtonByRegex(/^(next|continue|confirm|next step|continue »)$/i, 60);
                    if (nextKeyBtn) {
                        try {
                            nextKeyBtn.scrollIntoView({ behavior: 'smooth', block: 'center' });
                            window.scrollTo(0, document.body.scrollHeight);
                        } catch (e) {}
                        var nkc = getRectCenter(nextKeyBtn);
                        bridge.requestNativeTwoFaTap('twofa_step', 'Key saved — moving to code entry...', nkc.x, nkc.y);
                        return;
                    }
                }

                // 4.5 Also check any visible Next/Continue button or scroll down if button is below viewport fold
                var anyNextBtn = findButtonByRegex(/^(next|continue|confirm|next step|continue »)$/i, 60);
                if (anyNextBtn) {
                    try {
                        anyNextBtn.scrollIntoView({ behavior: 'smooth', block: 'center' });
                        window.scrollTo(0, document.body.scrollHeight);
                    } catch (e) {}
                    var anc = getRectCenter(anyNextBtn);
                    bridge.requestNativeTwoFaTap('twofa_step', 'Advancing to next step...', anc.x, anc.y);
                    return;
                } else {
                    // If button is not in viewport yet, scroll down automatically
                    try { window.scrollBy(0, 300); } catch (e) {}
                }

                // 5. Select "Authentication app" option on m.facebook.com (supports long radio/card descriptions up to 220 chars!)
                var radios = document.querySelectorAll('input[type="radio"]');
                var radioNeedsClick = null;
                var radioAlreadyChecked = false;
                for (var r = 0; r < radios.length; r++) {
                    var rad = radios[r];
                    var rowContainer = rad.closest('label, li, [role="radio"], [role="button"], div');
                    var rowText = ((rowContainer && rowContainer.innerText) || '').toLowerCase();
                    if (/authentication app|authenticator|third-party/.test(rowText)) {
                        if (rad.checked) {
                            radioAlreadyChecked = true;
                        } else {
                            var clickEl = isVisible(rad) ? rad : (rowContainer && isVisible(rowContainer) ? rowContainer : null);
                            if (clickEl) radioNeedsClick = clickEl;
                        }
                        break;
                    }
                }

                if (radioNeedsClick) {
                    var rrc = getRectCenter(radioNeedsClick);
                    bridge.requestNativeTwoFaTap('twofa_step', 'Selecting Authentication app...', rrc.x, rrc.y);
                    return;
                }

                if (!radioAlreadyChecked) {
                    var authOptionBtn = findButtonByRegex(/(use authentication app|authentication app|authenticator app|third-party app)/i, 220);
                    if (authOptionBtn) {
                        var aoc = getRectCenter(authOptionBtn);
                        bridge.requestNativeTwoFaTap('twofa_step', 'Opening Authentication app option...', aoc.x, aoc.y);
                        return;
                    }
                }

                // 6. Accounts Center account selection if Facebook redirects there
                if (/choose an account|who is this for/i.test(bodyLower) && lowerHref.indexOf('accountscenter') !== -1) {
                    var fbAccBtn = findButtonByRegex(/facebook/i, 120);
                    if (fbAccBtn) {
                        var fac = getRectCenter(fbAccBtn);
                        bridge.requestNativeTwoFaTap('twofa_step', 'Selecting Facebook account...', fac.x, fac.y);
                        return;
                    }
                }

                // 7. Intro / Settings "Get started" / "Turn on" / "Set up" / "Next" / "Continue"
                var stepBtn = findButtonByRegex(/^(get started|turn on|turn on two-factor authentication|set up|next|continue)$/i, 60);
                if (stepBtn) {
                    var sc = getRectCenter(stepBtn);
                    bridge.requestNativeTwoFaTap('twofa_step', 'Advancing 2FA setup on m.facebook.com...', sc.x, sc.y);
                    return;
                }
            } catch (e) {}
        })();
    """.trimIndent()
}
