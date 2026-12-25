document.addEventListener("DOMContentLoaded", function () {

    // Initialise Lucide icons
    if (typeof lucide !== "undefined") {
        lucide.createIcons();
    }

    // Retrieve all report detail buttons
    const detailButtons = document.querySelectorAll(
        ".details-btn"
    );

    // Open report details modal
    detailButtons.forEach(function (button) {

        button.addEventListener("click", function () {

            const modalId = button.dataset.dialog;

            const modal = document.getElementById(modalId);

            if (modal && !modal.open) {

                modal.showModal();

                document.body.classList.add("modal-open");

                modal.scrollTop = 0;
            }

        });

    });

    // Retrieve all report modals
    const modals = document.querySelectorAll(
        ".report-modal"
    );

    modals.forEach(function (modal) {

        // Close modal when clicking outside
        modal.addEventListener("click", function (event) {

            if (event.target === modal) {

                const rect = modal.getBoundingClientRect();

                const outside =
                    event.clientX < rect.left ||
                    event.clientX > rect.right ||
                    event.clientY < rect.top ||
                    event.clientY > rect.bottom;

                if (outside) {
                    modal.close();
                }
            }

        });

        // Restore page scrolling
        modal.addEventListener("close", function () {

            document.body.classList.remove("modal-open");

        });

    });

});