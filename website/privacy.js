// Reading Progress Bar
window.addEventListener("scroll", () => {
  const scrollTop = document.documentElement.scrollTop || document.body.scrollTop;
  const scrollHeight = document.documentElement.scrollHeight - document.documentElement.clientHeight;
  const scrolled = (scrollTop / scrollHeight) * 100;
  document.getElementById("progressBar").style.width = scrolled + "%";
});

// Intersection Observer for Smooth Card Reveal & Active TOC Highlight
const cards = document.querySelectorAll(".glass-card");
const navLinks = document.querySelectorAll(".toc-list a");

const observer = new IntersectionObserver(
  (entries) => {
    entries.forEach((entry) => {
      if (entry.isIntersecting) {
        entry.target.classList.add("visible");
        const id = entry.target.getAttribute("id");
        navLinks.forEach((link) => {
          link.classList.toggle("active", link.getAttribute("href") === "#" + id);
        });
      }
    });
  },
  {
    threshold: 0.15,
    rootMargin: "-40px 0px -40px 0px",
  },
);

cards.forEach((card) => observer.observe(card));
