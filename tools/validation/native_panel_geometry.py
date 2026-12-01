"""Independent screen-space model for fitted machine captures."""
import math
import struct


def _float32(value):
    return struct.unpack(">f", struct.pack(">f", value))[0]


def fitted_panel(view_width, view_height, canvas_width, canvas_height):
    """Match the public six-pixel fit in GUI units, without using captured bounds."""
    margin = min(6, (min(view_width, view_height) - 1) / 2)
    scale = _float32(min(1, (view_width - 2 * margin) / canvas_width,
                         (view_height - 2 * margin) / canvas_height))
    x = _float32((view_width - canvas_width * scale) / 2)
    y = _float32((view_height - canvas_height * scale) / 2)
    return x, y, scale


def screen_rect(view, left, top, right, bottom):
    x, y, scale = view
    return x + left * scale, y + top * scale, x + right * scale, y + bottom * scale


def outer_bounds(rect):
    left, top, right, bottom = rect
    return math.floor(left), math.floor(top), math.ceil(right), math.ceil(bottom)


def pixel_rect(rect, scale_x=1, scale_y=1):
    """Use the native crop's Math.round convention on all four absolute edges."""
    return tuple(math.floor(value * scale + 0.5)
                 for value, scale in zip(rect, (scale_x, scale_y, scale_x, scale_y)))


def pixel_point(view, x, y):
    left, top, _right, _bottom = pixel_rect(screen_rect(view, x, y, x + 1, y + 1))
    return left, top
