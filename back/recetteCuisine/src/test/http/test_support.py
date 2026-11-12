"""Vérifie le verdict du harnais Bash sans serveur ni base (bibliothèque standard)."""
from pathlib import Path
import subprocess
import tempfile
import unittest


class SupportTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.directory = tempfile.mkdtemp(prefix="recette-harnais-")
        print(f"Temporaires conservés : {cls.directory}")
        cls.support = Path(__file__).with_name("support.sh")

    def run_bash(self, code):
        return subprocess.run(
            ["bash", "-c", 'set -uo pipefail; source "$1"; TMP=$2; ' + code,
             "test-support", str(self.support), self.directory],
            capture_output=True, text=True, timeout=10,
        )

    def test_assertion_metier_fausse_rend_le_bilan_non_nul(self):
        result = self.run_bash('R=\'{"nombreVues":999}\'; assert_json vues \'.nombreVues == 2\'; bilan')
        self.assertEqual(1, result.returncode, result.stderr)
        self.assertIn("0 OK, 1 KO", result.stdout)

    def test_assertion_valide_et_arguments_jq(self):
        result = self.run_bash('R=\'{"id":42}\'; assert_json identite \'.id == $id\' --argjson id 42; bilan')
        self.assertEqual(0, result.returncode, result.stderr)
        self.assertIn("1 OK, 0 KO", result.stdout)

    def test_json_malforme_ne_passe_pas(self):
        result = self.run_bash('R="pas du JSON"; assert_json format \'.id == 1\'; bilan')
        self.assertEqual(1, result.returncode, result.stderr)

    def test_champ_absent_ne_passe_pas(self):
        result = self.run_bash('R="{}"; assert_json secret \'.favori == true\'; bilan')
        self.assertEqual(1, result.returncode, result.stderr)

    def test_comptes_conservent_les_compteurs_et_le_jeton(self):
        result = self.run_bash('''
            N=test
            req() { verdict true "$1"; CODE=$2; R='{"accessToken":"jeton"}'; }
            compte a TA
            [ "$TA" = jeton ] || exit 9
            bilan
        ''')
        self.assertEqual(0, result.returncode, result.stderr)
        self.assertIn("3 OK, 0 KO", result.stdout)

    def test_preparation_invalide_arrete_le_scenario(self):
        result = self.run_bash('N=test; req() { CODE=409; R="{}"; }; compte a TA')
        self.assertEqual(2, result.returncode, result.stderr)

    def test_erreur_transport_arrete_le_scenario(self):
        result = self.run_bash('B=http://unused; curl() { return 7; }; req connexion 200 GET / ""')
        self.assertEqual(2, result.returncode, result.stderr)

    def test_type_de_contenu_explicite_remplace_le_defaut(self):
        result = self.run_bash('''
            B=http://unused
            curl() {
                local argument nombre=0
                for argument in "$@"; do
                    case "$argument" in
                        'Content-Type: application/json') return 9;;
                        'Content-Type: application/x-www-form-urlencoded') nombre=$((nombre + 1));;
                    esac
                done
                [ "$nombre" -eq 1 ] || return 9
                printf '{}' > "$TMP/r.json"
                printf 403
            }
            req formulaire 403 POST / '' '{}' -H 'Content-Type: application/x-www-form-urlencoded'
            bilan
        ''')
        self.assertEqual(0, result.returncode, result.stderr)
        self.assertIn("1 OK, 0 KO", result.stdout)


if __name__ == "__main__":
    unittest.main(verbosity=2)
