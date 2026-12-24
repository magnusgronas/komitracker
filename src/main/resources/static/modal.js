document.addEventListener("htmx:afterSwap", (e) => {
  if (e.target.id === "card-modal" && !e.tagert.open) e.target.showModal();
});

document.addEventListener("click", (e) => {
    const modal = document.getElementById("card-modal");
    if (modal && e.target === modal) modal.close();
})
