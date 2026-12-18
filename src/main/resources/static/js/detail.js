(function () {
  var themeDefaults = {
    '--theme-green': '#198754',
    '--theme-teal': '#0dcaf0',
    '--theme-yellow': '#ffc107'
  };
  var themePickers = {
    '--theme-green': 'themeGreen',
    '--theme-teal': 'themeTeal',
    '--theme-yellow': 'themeYellow'
  };

  function confirmBeforeSubmit() {
    document.querySelectorAll('form[data-confirm]').forEach(function (form) {
      form.addEventListener('submit', function (event) {
        if (!confirm(form.dataset.confirm)) {
          event.preventDefault();
        }
      });
    });
  }

  function rejectNegativeBudget() {
    document.querySelectorAll('form[data-budget-form]').forEach(
        function (form) {
          form.addEventListener('submit', function (event) {
            var value = parseFloat(form.elements['value'].value);
            if (!isNaN(value) && value < 0) {
              alert('Budget cannot be negative.');
              event.preventDefault();
            }
          });
        });
  }

  function submitOnChange() {
    document.querySelectorAll('[data-submit-on-change]').forEach(
        function (input) {
          input.addEventListener('change', function () {
            input.form.submit();
          });
        });
  }

  function prefillPaymentDate() {
    var modal = document.getElementById('addPaymentModal');
    if (!modal) {
      return;
    }
    modal.addEventListener('show.bs.modal', function (event) {
      var date = event.relatedTarget && event.relatedTarget.dataset.paymentDate;
      if (date) {
        modal.querySelector('input[name="date"]').value = date;
      }
    });
  }

  function applyTheme(varName, value) {
    document.documentElement.style.setProperty(varName, value);
  }

  function initThemePickers() {
    Object.keys(themePickers).forEach(function (varName) {
      var input = document.getElementById(themePickers[varName]);
      var saved = localStorage.getItem('pa' + varName);
      if (saved) {
        applyTheme(varName, saved);
        if (input) {
          input.value = saved;
        }
      }
      if (input) {
        input.addEventListener('input', function () {
          applyTheme(varName, input.value);
          localStorage.setItem('pa' + varName, input.value);
        });
      }
    });
    var reset = document.getElementById('themeReset');
    if (reset) {
      reset.addEventListener('click', function () {
        Object.keys(themeDefaults).forEach(function (varName) {
          applyTheme(varName, themeDefaults[varName]);
          localStorage.removeItem('pa' + varName);
          var input = document.getElementById(themePickers[varName]);
          if (input) {
            input.value = themeDefaults[varName];
          }
        });
      });
    }
  }

  function init() {
    confirmBeforeSubmit();
    rejectNegativeBudget();
    submitOnChange();
    prefillPaymentDate();
    initThemePickers();
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', init);
  } else {
    init();
  }
})();
