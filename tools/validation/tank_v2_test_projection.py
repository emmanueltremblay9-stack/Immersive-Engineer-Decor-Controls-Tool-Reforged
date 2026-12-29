"""Exact V2 catalogue-count change over the retained V36 test."""
import hashlib

PATH = "src/main/java/com/oblixorprime/engineersdecorreforged/gametest/ExternalFluidloggingGameTests.java"
PREVIOUS = "45d7f1358e70a250891d939056ae4a9af7d23e9745e7e4f3d509eaae662518b1"
CURRENT = "886113b45d7163f0f1843388e8c2918c204861c9967abd3df2fba097123d2d5a"
OLD = b'tankVariants, 3L, "three formed tank types join the existing catalogue"'
NEW = b'tankVariants, 6L, "three current and three retained legacy formed tank blocks"'


def digest(data):
    return hashlib.sha256(data).hexdigest()


def project(path, data, *, strict=False):
    if path != PATH:
        return data
    actual = digest(data)
    if actual == PREVIOUS:
        return data
    if actual == CURRENT:
        if data.count(NEW) != 1:
            raise AssertionError("Ambiguous tank catalogue count")
        previous = data.replace(NEW, OLD, 1)
        if digest(previous) != PREVIOUS:
            raise AssertionError("Tank catalogue test changed outside the count")
        return previous
    if strict:
        raise AssertionError("Unrecognized #210 candidate bytes (tank catalogue test): " + path)
    return data
