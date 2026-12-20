from pathlib import Path
import re

p = Path(__file__).resolve().parents[1] / "app/src/main/java/com/kam/kampm/ui/components/VaultIconRegistry.kt"
text = p.read_text(encoding="utf-8")
text = re.sub(r'tr\(("(?:\\.|[^"\\])*")\)', r"\1", text)
text = text.replace("import com.kam.kampm.i18n.tr\n\n", "")
p.write_text(text, encoding="utf-8")
print("remaining_tr", text.count("tr("))
