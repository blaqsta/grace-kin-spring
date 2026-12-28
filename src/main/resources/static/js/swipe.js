(() => {
    "use strict";
    const card = document.getElementById("swipe-card");
    const surface = document.getElementById("swipe-surface");
    const form = document.getElementById("swipe-form");
    if (!card || !surface || !form) return;
    const passButton = document.getElementById("pass-button");
    const likeButton = document.getElementById("like-button");
    let gesture = null, busy = false;
    const paint = dx => {
        card.style.setProperty("--drag-x", dx + "px");
        card.style.setProperty("--drag-rotation", Math.max(-16, Math.min(16, dx / 18)) + "deg");
        card.style.setProperty("--like-strength", Math.max(0, Math.min(1, dx / 90)));
        card.style.setProperty("--pass-strength", Math.max(0, Math.min(1, -dx / 90)));
    };
    const reset = () => { card.classList.remove("dragging"); paint(0); };
    const submitDecision = button => { if (!busy) form.requestSubmit(button); };
    // Both mouse/touch gestures and accessible buttons use the same CSRF-protected MVC form.
    form.addEventListener("submit", event => {
        event.preventDefault();
        if (busy) return;
        const button = event.submitter;
        if (button !== likeButton && button !== passButton) return;
        busy = true; gesture = null;
        card.classList.remove("dragging"); card.classList.add("departing");
        paint((button === likeButton ? 1 : -1) * card.offsetWidth * 1.3);
        // Native submit does not include the clicked submit button, so preserve its value.
        const direction = document.createElement("input");
        direction.type = "hidden"; direction.name = "direction"; direction.value = button.value;
        form.append(direction); passButton.disabled = true; likeButton.disabled = true;
        setTimeout(() => HTMLFormElement.prototype.submit.call(form),
            matchMedia("(prefers-reduced-motion: reduce)").matches ? 0 : 240);
    });
    surface.addEventListener("pointerdown", event => {
        if (busy || !event.isPrimary || event.button !== 0) return;
        gesture = {id:event.pointerId,x:event.clientX,y:event.clientY,dx:0,mode:null};
        surface.setPointerCapture(event.pointerId);
    });
    surface.addEventListener("pointermove", event => {
        if (!gesture || event.pointerId !== gesture.id) return;
        gesture.dx = event.clientX - gesture.x; const dy = event.clientY - gesture.y;
        if (!gesture.mode && Math.hypot(gesture.dx,dy)>9)
            gesture.mode = Math.abs(gesture.dx)>Math.abs(dy)*1.15 ? "horizontal" : "vertical";
        if (gesture.mode !== "horizontal") return;
        card.classList.add("dragging"); paint(gesture.dx);
    });
    surface.addEventListener("pointerup", event => {
        if (!gesture || gesture.id !== event.pointerId) return;
        const {dx,mode} = gesture; gesture = null;
        const threshold = Math.max(65,Math.min(105,card.offsetWidth*.24));
        if (mode==="horizontal" && Math.abs(dx)>=threshold) submitDecision(dx>0?likeButton:passButton);
        else reset();
    });
    const cancel = event => { if (gesture && gesture.id === event.pointerId) { gesture=null; reset(); } };
    surface.addEventListener("pointercancel",cancel);
    surface.addEventListener("lostpointercapture",cancel);
    document.addEventListener("keydown",event => {
        if (event.altKey||event.ctrlKey||event.metaKey||event.shiftKey||event.repeat
            ||event.target.closest("input,textarea,select,button,a,[contenteditable]")) return;
        if (event.key==="ArrowLeft"||event.key==="ArrowRight") {
            event.preventDefault(); submitDecision(event.key==="ArrowLeft"?passButton:likeButton);
        }
    });
    window.addEventListener("pageshow", event => { if(event.persisted) window.location.reload(); });
})();
