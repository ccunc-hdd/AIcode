import { getCurrentInstance, inject, ref, computed, unref, readonly, getCurrentScope, onScopeDispose, watch, onMounted, isRef, warn, provide, defineComponent, openBlock, createElementBlock, mergeProps, renderSlot, createElementVNode, normalizeClass, createVNode, Transition, withCtx, withDirectives, normalizeStyle, createTextVNode, toDisplayString, vShow, shallowReactive, createBlock, createCommentVNode, resolveDynamicComponent, Fragment, withModifiers, nextTick, isVNode, render, reactive, resolveComponent, resolveDirective, renderList } from '/vue-proxy.js';
import * as echarts from '/echarts-proxy.js';

const configProviderContextKey = Symbol();

const defaultNamespace = "el";
const statePrefix = "is-";
const _bem = (namespace, block, blockSuffix, element, modifier) => {
  let cls = `${namespace}-${block}`;
  if (blockSuffix) {
    cls += `-${blockSuffix}`;
  }
  if (element) {
    cls += `__${element}`;
  }
  if (modifier) {
    cls += `--${modifier}`;
  }
  return cls;
};
const namespaceContextKey = Symbol("namespaceContextKey");
const useGetDerivedNamespace = (namespaceOverrides) => {
  const derivedNamespace = namespaceOverrides || (getCurrentInstance() ? inject(namespaceContextKey, ref(defaultNamespace)) : ref(defaultNamespace));
  const namespace = computed(() => {
    return unref(derivedNamespace) || defaultNamespace;
  });
  return namespace;
};
const useNamespace = (block, namespaceOverrides) => {
  const namespace = useGetDerivedNamespace(namespaceOverrides);
  const b = (blockSuffix = "") => _bem(namespace.value, block, blockSuffix, "", "");
  const e = (element) => element ? _bem(namespace.value, block, "", element, "") : "";
  const m = (modifier) => modifier ? _bem(namespace.value, block, "", "", modifier) : "";
  const be = (blockSuffix, element) => blockSuffix && element ? _bem(namespace.value, block, blockSuffix, element, "") : "";
  const em = (element, modifier) => element && modifier ? _bem(namespace.value, block, "", element, modifier) : "";
  const bm = (blockSuffix, modifier) => blockSuffix && modifier ? _bem(namespace.value, block, blockSuffix, "", modifier) : "";
  const bem = (blockSuffix, element, modifier) => blockSuffix && element && modifier ? _bem(namespace.value, block, blockSuffix, element, modifier) : "";
  const is = (name, ...args) => {
    const state = args.length >= 1 ? args[0] : true;
    return name && state ? `${statePrefix}${name}` : "";
  };
  const cssVar = (object) => {
    const styles = {};
    for (const key in object) {
      if (object[key]) {
        styles[`--${namespace.value}-${key}`] = object[key];
      }
    }
    return styles;
  };
  const cssVarBlock = (object) => {
    const styles = {};
    for (const key in object) {
      if (object[key]) {
        styles[`--${namespace.value}-${block}-${key}`] = object[key];
      }
    }
    return styles;
  };
  const cssVarName = (name) => `--${namespace.value}-${name}`;
  const cssVarBlockName = (name) => `--${namespace.value}-${block}-${name}`;
  return {
    namespace,
    b,
    e,
    m,
    be,
    em,
    bm,
    bem,
    is,
    cssVar,
    cssVarName,
    cssVarBlock,
    cssVarBlockName
  };
};

/**
* @vue/shared v3.5.26
* (c) 2018-present Yuxi (Evan) You and Vue contributors
* @license MIT
**/

const hasOwnProperty$4 = Object.prototype.hasOwnProperty;
const hasOwn = (val, key) => hasOwnProperty$4.call(val, key);
const isArray$1 = Array.isArray;
const isFunction$1 = (val) => typeof val === "function";
const isString = (val) => typeof val === "string";
const isObject$2 = (val) => val !== null && typeof val === "object";

/** Detect free variable `global` from Node.js. */
var freeGlobal = typeof global == 'object' && global && global.Object === Object && global;

/** Detect free variable `self`. */
var freeSelf = typeof self == 'object' && self && self.Object === Object && self;

/** Used as a reference to the global object. */
var root = freeGlobal || freeSelf || Function('return this')();

/** Built-in value references. */
var Symbol$1 = root.Symbol;

/** Used for built-in method references. */
var objectProto$4 = Object.prototype;

/** Used to check objects for own properties. */
var hasOwnProperty$3 = objectProto$4.hasOwnProperty;

/**
 * Used to resolve the
 * [`toStringTag`](http://ecma-international.org/ecma-262/7.0/#sec-object.prototype.tostring)
 * of values.
 */
var nativeObjectToString$1 = objectProto$4.toString;

/** Built-in value references. */
var symToStringTag$1 = Symbol$1 ? Symbol$1.toStringTag : undefined;

/**
 * A specialized version of `baseGetTag` which ignores `Symbol.toStringTag` values.
 *
 * @private
 * @param {*} value The value to query.
 * @returns {string} Returns the raw `toStringTag`.
 */
function getRawTag(value) {
  var isOwn = hasOwnProperty$3.call(value, symToStringTag$1),
      tag = value[symToStringTag$1];

  try {
    value[symToStringTag$1] = undefined;
    var unmasked = true;
  } catch (e) {}

  var result = nativeObjectToString$1.call(value);
  if (unmasked) {
    if (isOwn) {
      value[symToStringTag$1] = tag;
    } else {
      delete value[symToStringTag$1];
    }
  }
  return result;
}

/** Used for built-in method references. */
var objectProto$3 = Object.prototype;

/**
 * Used to resolve the
 * [`toStringTag`](http://ecma-international.org/ecma-262/7.0/#sec-object.prototype.tostring)
 * of values.
 */
var nativeObjectToString = objectProto$3.toString;

/**
 * Converts `value` to a string using `Object.prototype.toString`.
 *
 * @private
 * @param {*} value The value to convert.
 * @returns {string} Returns the converted string.
 */
function objectToString(value) {
  return nativeObjectToString.call(value);
}

/** `Object#toString` result references. */
var nullTag = '[object Null]',
    undefinedTag = '[object Undefined]';

/** Built-in value references. */
var symToStringTag = Symbol$1 ? Symbol$1.toStringTag : undefined;

/**
 * The base implementation of `getTag` without fallbacks for buggy environments.
 *
 * @private
 * @param {*} value The value to query.
 * @returns {string} Returns the `toStringTag`.
 */
function baseGetTag(value) {
  if (value == null) {
    return value === undefined ? undefinedTag : nullTag;
  }
  return (symToStringTag && symToStringTag in Object(value))
    ? getRawTag(value)
    : objectToString(value);
}

/**
 * Checks if `value` is object-like. A value is object-like if it's not `null`
 * and has a `typeof` result of "object".
 *
 * @static
 * @memberOf _
 * @since 4.0.0
 * @category Lang
 * @param {*} value The value to check.
 * @returns {boolean} Returns `true` if `value` is object-like, else `false`.
 * @example
 *
 * _.isObjectLike({});
 * // => true
 *
 * _.isObjectLike([1, 2, 3]);
 * // => true
 *
 * _.isObjectLike(_.noop);
 * // => false
 *
 * _.isObjectLike(null);
 * // => false
 */
function isObjectLike(value) {
  return value != null && typeof value == 'object';
}

/** `Object#toString` result references. */
var symbolTag = '[object Symbol]';

/**
 * Checks if `value` is classified as a `Symbol` primitive or object.
 *
 * @static
 * @memberOf _
 * @since 4.0.0
 * @category Lang
 * @param {*} value The value to check.
 * @returns {boolean} Returns `true` if `value` is a symbol, else `false`.
 * @example
 *
 * _.isSymbol(Symbol.iterator);
 * // => true
 *
 * _.isSymbol('abc');
 * // => false
 */
function isSymbol(value) {
  return typeof value == 'symbol' ||
    (isObjectLike(value) && baseGetTag(value) == symbolTag);
}

/**
 * A specialized version of `_.map` for arrays without support for iteratee
 * shorthands.
 *
 * @private
 * @param {Array} [array] The array to iterate over.
 * @param {Function} iteratee The function invoked per iteration.
 * @returns {Array} Returns the new mapped array.
 */
function arrayMap(array, iteratee) {
  var index = -1,
      length = array == null ? 0 : array.length,
      result = Array(length);

  while (++index < length) {
    result[index] = iteratee(array[index], index, array);
  }
  return result;
}

/**
 * Checks if `value` is classified as an `Array` object.
 *
 * @static
 * @memberOf _
 * @since 0.1.0
 * @category Lang
 * @param {*} value The value to check.
 * @returns {boolean} Returns `true` if `value` is an array, else `false`.
 * @example
 *
 * _.isArray([1, 2, 3]);
 * // => true
 *
 * _.isArray(document.body.children);
 * // => false
 *
 * _.isArray('abc');
 * // => false
 *
 * _.isArray(_.noop);
 * // => false
 */
var isArray = Array.isArray;

/** Used to convert symbols to primitives and strings. */
var symbolProto = Symbol$1 ? Symbol$1.prototype : undefined,
    symbolToString = symbolProto ? symbolProto.toString : undefined;

/**
 * The base implementation of `_.toString` which doesn't convert nullish
 * values to empty strings.
 *
 * @private
 * @param {*} value The value to process.
 * @returns {string} Returns the string.
 */
function baseToString(value) {
  // Exit early for strings to avoid a performance hit in some environments.
  if (typeof value == 'string') {
    return value;
  }
  if (isArray(value)) {
    // Recursively convert values (susceptible to call stack limits).
    return arrayMap(value, baseToString) + '';
  }
  if (isSymbol(value)) {
    return symbolToString ? symbolToString.call(value) : '';
  }
  var result = (value + '');
  return (result == '0' && (1 / value) == -Infinity) ? '-0' : result;
}

/**
 * Checks if `value` is the
 * [language type](http://www.ecma-international.org/ecma-262/7.0/#sec-ecmascript-language-types)
 * of `Object`. (e.g. arrays, functions, objects, regexes, `new Number(0)`, and `new String('')`)
 *
 * @static
 * @memberOf _
 * @since 0.1.0
 * @category Lang
 * @param {*} value The value to check.
 * @returns {boolean} Returns `true` if `value` is an object, else `false`.
 * @example
 *
 * _.isObject({});
 * // => true
 *
 * _.isObject([1, 2, 3]);
 * // => true
 *
 * _.isObject(_.noop);
 * // => true
 *
 * _.isObject(null);
 * // => false
 */
function isObject$1(value) {
  var type = typeof value;
  return value != null && (type == 'object' || type == 'function');
}

/** `Object#toString` result references. */
var asyncTag = '[object AsyncFunction]',
    funcTag = '[object Function]',
    genTag = '[object GeneratorFunction]',
    proxyTag = '[object Proxy]';

/**
 * Checks if `value` is classified as a `Function` object.
 *
 * @static
 * @memberOf _
 * @since 0.1.0
 * @category Lang
 * @param {*} value The value to check.
 * @returns {boolean} Returns `true` if `value` is a function, else `false`.
 * @example
 *
 * _.isFunction(_);
 * // => true
 *
 * _.isFunction(/abc/);
 * // => false
 */
function isFunction(value) {
  if (!isObject$1(value)) {
    return false;
  }
  // The use of `Object#toString` avoids issues with the `typeof` operator
  // in Safari 9 which returns 'object' for typed arrays and other constructors.
  var tag = baseGetTag(value);
  return tag == funcTag || tag == genTag || tag == asyncTag || tag == proxyTag;
}

/** Used to detect overreaching core-js shims. */
var coreJsData = root['__core-js_shared__'];

/** Used to detect methods masquerading as native. */
var maskSrcKey = (function() {
  var uid = /[^.]+$/.exec(coreJsData && coreJsData.keys && coreJsData.keys.IE_PROTO || '');
  return uid ? ('Symbol(src)_1.' + uid) : '';
}());

/**
 * Checks if `func` has its source masked.
 *
 * @private
 * @param {Function} func The function to check.
 * @returns {boolean} Returns `true` if `func` is masked, else `false`.
 */
function isMasked(func) {
  return !!maskSrcKey && (maskSrcKey in func);
}

/** Used for built-in method references. */
var funcProto$1 = Function.prototype;

/** Used to resolve the decompiled source of functions. */
var funcToString$1 = funcProto$1.toString;

/**
 * Converts `func` to its source code.
 *
 * @private
 * @param {Function} func The function to convert.
 * @returns {string} Returns the source code.
 */
function toSource(func) {
  if (func != null) {
    try {
      return funcToString$1.call(func);
    } catch (e) {}
    try {
      return (func + '');
    } catch (e) {}
  }
  return '';
}

/**
 * Used to match `RegExp`
 * [syntax characters](http://ecma-international.org/ecma-262/7.0/#sec-patterns).
 */
var reRegExpChar = /[\\^$.*+?()[\]{}|]/g;

/** Used to detect host constructors (Safari). */
var reIsHostCtor = /^\[object .+?Constructor\]$/;

/** Used for built-in method references. */
var funcProto = Function.prototype,
    objectProto$2 = Object.prototype;

/** Used to resolve the decompiled source of functions. */
var funcToString = funcProto.toString;

/** Used to check objects for own properties. */
var hasOwnProperty$2 = objectProto$2.hasOwnProperty;

/** Used to detect if a method is native. */
var reIsNative = RegExp('^' +
  funcToString.call(hasOwnProperty$2).replace(reRegExpChar, '\\$&')
  .replace(/hasOwnProperty|(function).*?(?=\\\()| for .+?(?=\\\])/g, '$1.*?') + '$'
);

/**
 * The base implementation of `_.isNative` without bad shim checks.
 *
 * @private
 * @param {*} value The value to check.
 * @returns {boolean} Returns `true` if `value` is a native function,
 *  else `false`.
 */
function baseIsNative(value) {
  if (!isObject$1(value) || isMasked(value)) {
    return false;
  }
  var pattern = isFunction(value) ? reIsNative : reIsHostCtor;
  return pattern.test(toSource(value));
}

/**
 * Gets the value at `key` of `object`.
 *
 * @private
 * @param {Object} [object] The object to query.
 * @param {string} key The key of the property to get.
 * @returns {*} Returns the property value.
 */
function getValue(object, key) {
  return object == null ? undefined : object[key];
}

/**
 * Gets the native function at `key` of `object`.
 *
 * @private
 * @param {Object} object The object to query.
 * @param {string} key The key of the method to get.
 * @returns {*} Returns the function if it's native, else `undefined`.
 */
function getNative(object, key) {
  var value = getValue(object, key);
  return baseIsNative(value) ? value : undefined;
}

/**
 * Performs a
 * [`SameValueZero`](http://ecma-international.org/ecma-262/7.0/#sec-samevaluezero)
 * comparison between two values to determine if they are equivalent.
 *
 * @static
 * @memberOf _
 * @since 4.0.0
 * @category Lang
 * @param {*} value The value to compare.
 * @param {*} other The other value to compare.
 * @returns {boolean} Returns `true` if the values are equivalent, else `false`.
 * @example
 *
 * var object = { 'a': 1 };
 * var other = { 'a': 1 };
 *
 * _.eq(object, object);
 * // => true
 *
 * _.eq(object, other);
 * // => false
 *
 * _.eq('a', 'a');
 * // => true
 *
 * _.eq('a', Object('a'));
 * // => false
 *
 * _.eq(NaN, NaN);
 * // => true
 */
function eq(value, other) {
  return value === other || (value !== value && other !== other);
}

/** Used to match property names within property paths. */
var reIsDeepProp = /\.|\[(?:[^[\]]*|(["'])(?:(?!\1)[^\\]|\\.)*?\1)\]/,
    reIsPlainProp = /^\w*$/;

/**
 * Checks if `value` is a property name and not a property path.
 *
 * @private
 * @param {*} value The value to check.
 * @param {Object} [object] The object to query keys on.
 * @returns {boolean} Returns `true` if `value` is a property name, else `false`.
 */
function isKey(value, object) {
  if (isArray(value)) {
    return false;
  }
  var type = typeof value;
  if (type == 'number' || type == 'symbol' || type == 'boolean' ||
      value == null || isSymbol(value)) {
    return true;
  }
  return reIsPlainProp.test(value) || !reIsDeepProp.test(value) ||
    (object != null && value in Object(object));
}

/* Built-in method references that are verified to be native. */
var nativeCreate = getNative(Object, 'create');

/**
 * Removes all key-value entries from the hash.
 *
 * @private
 * @name clear
 * @memberOf Hash
 */
function hashClear() {
  this.__data__ = nativeCreate ? nativeCreate(null) : {};
  this.size = 0;
}

/**
 * Removes `key` and its value from the hash.
 *
 * @private
 * @name delete
 * @memberOf Hash
 * @param {Object} hash The hash to modify.
 * @param {string} key The key of the value to remove.
 * @returns {boolean} Returns `true` if the entry was removed, else `false`.
 */
function hashDelete(key) {
  var result = this.has(key) && delete this.__data__[key];
  this.size -= result ? 1 : 0;
  return result;
}

/** Used to stand-in for `undefined` hash values. */
var HASH_UNDEFINED$1 = '__lodash_hash_undefined__';

/** Used for built-in method references. */
var objectProto$1 = Object.prototype;

/** Used to check objects for own properties. */
var hasOwnProperty$1 = objectProto$1.hasOwnProperty;

/**
 * Gets the hash value for `key`.
 *
 * @private
 * @name get
 * @memberOf Hash
 * @param {string} key The key of the value to get.
 * @returns {*} Returns the entry value.
 */
function hashGet(key) {
  var data = this.__data__;
  if (nativeCreate) {
    var result = data[key];
    return result === HASH_UNDEFINED$1 ? undefined : result;
  }
  return hasOwnProperty$1.call(data, key) ? data[key] : undefined;
}

/** Used for built-in method references. */
var objectProto = Object.prototype;

/** Used to check objects for own properties. */
var hasOwnProperty = objectProto.hasOwnProperty;

/**
 * Checks if a hash value for `key` exists.
 *
 * @private
 * @name has
 * @memberOf Hash
 * @param {string} key The key of the entry to check.
 * @returns {boolean} Returns `true` if an entry for `key` exists, else `false`.
 */
function hashHas(key) {
  var data = this.__data__;
  return nativeCreate ? (data[key] !== undefined) : hasOwnProperty.call(data, key);
}

/** Used to stand-in for `undefined` hash values. */
var HASH_UNDEFINED = '__lodash_hash_undefined__';

/**
 * Sets the hash `key` to `value`.
 *
 * @private
 * @name set
 * @memberOf Hash
 * @param {string} key The key of the value to set.
 * @param {*} value The value to set.
 * @returns {Object} Returns the hash instance.
 */
function hashSet(key, value) {
  var data = this.__data__;
  this.size += this.has(key) ? 0 : 1;
  data[key] = (nativeCreate && value === undefined) ? HASH_UNDEFINED : value;
  return this;
}

/**
 * Creates a hash object.
 *
 * @private
 * @constructor
 * @param {Array} [entries] The key-value pairs to cache.
 */
function Hash(entries) {
  var index = -1,
      length = entries == null ? 0 : entries.length;

  this.clear();
  while (++index < length) {
    var entry = entries[index];
    this.set(entry[0], entry[1]);
  }
}

// Add methods to `Hash`.
Hash.prototype.clear = hashClear;
Hash.prototype['delete'] = hashDelete;
Hash.prototype.get = hashGet;
Hash.prototype.has = hashHas;
Hash.prototype.set = hashSet;

/**
 * Removes all key-value entries from the list cache.
 *
 * @private
 * @name clear
 * @memberOf ListCache
 */
function listCacheClear() {
  this.__data__ = [];
  this.size = 0;
}

/**
 * Gets the index at which the `key` is found in `array` of key-value pairs.
 *
 * @private
 * @param {Array} array The array to inspect.
 * @param {*} key The key to search for.
 * @returns {number} Returns the index of the matched value, else `-1`.
 */
function assocIndexOf(array, key) {
  var length = array.length;
  while (length--) {
    if (eq(array[length][0], key)) {
      return length;
    }
  }
  return -1;
}

/** Used for built-in method references. */
var arrayProto = Array.prototype;

/** Built-in value references. */
var splice = arrayProto.splice;

/**
 * Removes `key` and its value from the list cache.
 *
 * @private
 * @name delete
 * @memberOf ListCache
 * @param {string} key The key of the value to remove.
 * @returns {boolean} Returns `true` if the entry was removed, else `false`.
 */
function listCacheDelete(key) {
  var data = this.__data__,
      index = assocIndexOf(data, key);

  if (index < 0) {
    return false;
  }
  var lastIndex = data.length - 1;
  if (index == lastIndex) {
    data.pop();
  } else {
    splice.call(data, index, 1);
  }
  --this.size;
  return true;
}

/**
 * Gets the list cache value for `key`.
 *
 * @private
 * @name get
 * @memberOf ListCache
 * @param {string} key The key of the value to get.
 * @returns {*} Returns the entry value.
 */
function listCacheGet(key) {
  var data = this.__data__,
      index = assocIndexOf(data, key);

  return index < 0 ? undefined : data[index][1];
}

/**
 * Checks if a list cache value for `key` exists.
 *
 * @private
 * @name has
 * @memberOf ListCache
 * @param {string} key The key of the entry to check.
 * @returns {boolean} Returns `true` if an entry for `key` exists, else `false`.
 */
function listCacheHas(key) {
  return assocIndexOf(this.__data__, key) > -1;
}

/**
 * Sets the list cache `key` to `value`.
 *
 * @private
 * @name set
 * @memberOf ListCache
 * @param {string} key The key of the value to set.
 * @param {*} value The value to set.
 * @returns {Object} Returns the list cache instance.
 */
function listCacheSet(key, value) {
  var data = this.__data__,
      index = assocIndexOf(data, key);

  if (index < 0) {
    ++this.size;
    data.push([key, value]);
  } else {
    data[index][1] = value;
  }
  return this;
}

/**
 * Creates an list cache object.
 *
 * @private
 * @constructor
 * @param {Array} [entries] The key-value pairs to cache.
 */
function ListCache(entries) {
  var index = -1,
      length = entries == null ? 0 : entries.length;

  this.clear();
  while (++index < length) {
    var entry = entries[index];
    this.set(entry[0], entry[1]);
  }
}

// Add methods to `ListCache`.
ListCache.prototype.clear = listCacheClear;
ListCache.prototype['delete'] = listCacheDelete;
ListCache.prototype.get = listCacheGet;
ListCache.prototype.has = listCacheHas;
ListCache.prototype.set = listCacheSet;

/* Built-in method references that are verified to be native. */
var Map = getNative(root, 'Map');

/**
 * Removes all key-value entries from the map.
 *
 * @private
 * @name clear
 * @memberOf MapCache
 */
function mapCacheClear() {
  this.size = 0;
  this.__data__ = {
    'hash': new Hash,
    'map': new (Map || ListCache),
    'string': new Hash
  };
}

/**
 * Checks if `value` is suitable for use as unique object key.
 *
 * @private
 * @param {*} value The value to check.
 * @returns {boolean} Returns `true` if `value` is suitable, else `false`.
 */
function isKeyable(value) {
  var type = typeof value;
  return (type == 'string' || type == 'number' || type == 'symbol' || type == 'boolean')
    ? (value !== '__proto__')
    : (value === null);
}

/**
 * Gets the data for `map`.
 *
 * @private
 * @param {Object} map The map to query.
 * @param {string} key The reference key.
 * @returns {*} Returns the map data.
 */
function getMapData(map, key) {
  var data = map.__data__;
  return isKeyable(key)
    ? data[typeof key == 'string' ? 'string' : 'hash']
    : data.map;
}

/**
 * Removes `key` and its value from the map.
 *
 * @private
 * @name delete
 * @memberOf MapCache
 * @param {string} key The key of the value to remove.
 * @returns {boolean} Returns `true` if the entry was removed, else `false`.
 */
function mapCacheDelete(key) {
  var result = getMapData(this, key)['delete'](key);
  this.size -= result ? 1 : 0;
  return result;
}

/**
 * Gets the map value for `key`.
 *
 * @private
 * @name get
 * @memberOf MapCache
 * @param {string} key The key of the value to get.
 * @returns {*} Returns the entry value.
 */
function mapCacheGet(key) {
  return getMapData(this, key).get(key);
}

/**
 * Checks if a map value for `key` exists.
 *
 * @private
 * @name has
 * @memberOf MapCache
 * @param {string} key The key of the entry to check.
 * @returns {boolean} Returns `true` if an entry for `key` exists, else `false`.
 */
function mapCacheHas(key) {
  return getMapData(this, key).has(key);
}

/**
 * Sets the map `key` to `value`.
 *
 * @private
 * @name set
 * @memberOf MapCache
 * @param {string} key The key of the value to set.
 * @param {*} value The value to set.
 * @returns {Object} Returns the map cache instance.
 */
function mapCacheSet(key, value) {
  var data = getMapData(this, key),
      size = data.size;

  data.set(key, value);
  this.size += data.size == size ? 0 : 1;
  return this;
}

/**
 * Creates a map cache object to store key-value pairs.
 *
 * @private
 * @constructor
 * @param {Array} [entries] The key-value pairs to cache.
 */
function MapCache(entries) {
  var index = -1,
      length = entries == null ? 0 : entries.length;

  this.clear();
  while (++index < length) {
    var entry = entries[index];
    this.set(entry[0], entry[1]);
  }
}

// Add methods to `MapCache`.
MapCache.prototype.clear = mapCacheClear;
MapCache.prototype['delete'] = mapCacheDelete;
MapCache.prototype.get = mapCacheGet;
MapCache.prototype.has = mapCacheHas;
MapCache.prototype.set = mapCacheSet;

/** Error message constants. */
var FUNC_ERROR_TEXT = 'Expected a function';

/**
 * Creates a function that memoizes the result of `func`. If `resolver` is
 * provided, it determines the cache key for storing the result based on the
 * arguments provided to the memoized function. By default, the first argument
 * provided to the memoized function is used as the map cache key. The `func`
 * is invoked with the `this` binding of the memoized function.
 *
 * **Note:** The cache is exposed as the `cache` property on the memoized
 * function. Its creation may be customized by replacing the `_.memoize.Cache`
 * constructor with one whose instances implement the
 * [`Map`](http://ecma-international.org/ecma-262/7.0/#sec-properties-of-the-map-prototype-object)
 * method interface of `clear`, `delete`, `get`, `has`, and `set`.
 *
 * @static
 * @memberOf _
 * @since 0.1.0
 * @category Function
 * @param {Function} func The function to have its output memoized.
 * @param {Function} [resolver] The function to resolve the cache key.
 * @returns {Function} Returns the new memoized function.
 * @example
 *
 * var object = { 'a': 1, 'b': 2 };
 * var other = { 'c': 3, 'd': 4 };
 *
 * var values = _.memoize(_.values);
 * values(object);
 * // => [1, 2]
 *
 * values(other);
 * // => [3, 4]
 *
 * object.a = 2;
 * values(object);
 * // => [1, 2]
 *
 * // Modify the result cache.
 * values.cache.set(object, ['a', 'b']);
 * values(object);
 * // => ['a', 'b']
 *
 * // Replace `_.memoize.Cache`.
 * _.memoize.Cache = WeakMap;
 */
function memoize(func, resolver) {
  if (typeof func != 'function' || (resolver != null && typeof resolver != 'function')) {
    throw new TypeError(FUNC_ERROR_TEXT);
  }
  var memoized = function() {
    var args = arguments,
        key = resolver ? resolver.apply(this, args) : args[0],
        cache = memoized.cache;

    if (cache.has(key)) {
      return cache.get(key);
    }
    var result = func.apply(this, args);
    memoized.cache = cache.set(key, result) || cache;
    return result;
  };
  memoized.cache = new (memoize.Cache || MapCache);
  return memoized;
}

// Expose `MapCache`.
memoize.Cache = MapCache;

/** Used as the maximum memoize cache size. */
var MAX_MEMOIZE_SIZE = 500;

/**
 * A specialized version of `_.memoize` which clears the memoized function's
 * cache when it exceeds `MAX_MEMOIZE_SIZE`.
 *
 * @private
 * @param {Function} func The function to have its output memoized.
 * @returns {Function} Returns the new memoized function.
 */
function memoizeCapped(func) {
  var result = memoize(func, function(key) {
    if (cache.size === MAX_MEMOIZE_SIZE) {
      cache.clear();
    }
    return key;
  });

  var cache = result.cache;
  return result;
}

/** Used to match property names within property paths. */
var rePropName = /[^.[\]]+|\[(?:(-?\d+(?:\.\d+)?)|(["'])((?:(?!\2)[^\\]|\\.)*?)\2)\]|(?=(?:\.|\[\])(?:\.|\[\]|$))/g;

/** Used to match backslashes in property paths. */
var reEscapeChar = /\\(\\)?/g;

/**
 * Converts `string` to a property path array.
 *
 * @private
 * @param {string} string The string to convert.
 * @returns {Array} Returns the property path array.
 */
var stringToPath = memoizeCapped(function(string) {
  var result = [];
  if (string.charCodeAt(0) === 46 /* . */) {
    result.push('');
  }
  string.replace(rePropName, function(match, number, quote, subString) {
    result.push(quote ? subString.replace(reEscapeChar, '$1') : (number || match));
  });
  return result;
});

/**
 * Converts `value` to a string. An empty string is returned for `null`
 * and `undefined` values. The sign of `-0` is preserved.
 *
 * @static
 * @memberOf _
 * @since 4.0.0
 * @category Lang
 * @param {*} value The value to convert.
 * @returns {string} Returns the converted string.
 * @example
 *
 * _.toString(null);
 * // => ''
 *
 * _.toString(-0);
 * // => '-0'
 *
 * _.toString([1, 2, 3]);
 * // => '1,2,3'
 */
function toString$1(value) {
  return value == null ? '' : baseToString(value);
}

/**
 * Casts `value` to a path array if it's not one.
 *
 * @private
 * @param {*} value The value to inspect.
 * @param {Object} [object] The object to query keys on.
 * @returns {Array} Returns the cast property path array.
 */
function castPath(value, object) {
  if (isArray(value)) {
    return value;
  }
  return isKey(value, object) ? [value] : stringToPath(toString$1(value));
}

/**
 * Converts `value` to a string key if it's not a string or symbol.
 *
 * @private
 * @param {*} value The value to inspect.
 * @returns {string|symbol} Returns the key.
 */
function toKey(value) {
  if (typeof value == 'string' || isSymbol(value)) {
    return value;
  }
  var result = (value + '');
  return (result == '0' && (1 / value) == -Infinity) ? '-0' : result;
}

/**
 * The base implementation of `_.get` without support for default values.
 *
 * @private
 * @param {Object} object The object to query.
 * @param {Array|string} path The path of the property to get.
 * @returns {*} Returns the resolved value.
 */
function baseGet(object, path) {
  path = castPath(path, object);

  var index = 0,
      length = path.length;

  while (object != null && index < length) {
    object = object[toKey(path[index++])];
  }
  return (index && index == length) ? object : undefined;
}

/**
 * Gets the value at `path` of `object`. If the resolved value is
 * `undefined`, the `defaultValue` is returned in its place.
 *
 * @static
 * @memberOf _
 * @since 3.7.0
 * @category Object
 * @param {Object} object The object to query.
 * @param {Array|string} path The path of the property to get.
 * @param {*} [defaultValue] The value returned for `undefined` resolved values.
 * @returns {*} Returns the resolved value.
 * @example
 *
 * var object = { 'a': [{ 'b': { 'c': 3 } }] };
 *
 * _.get(object, 'a[0].b.c');
 * // => 3
 *
 * _.get(object, ['a', '0', 'b', 'c']);
 * // => 3
 *
 * _.get(object, 'a.b.c', 'default');
 * // => 'default'
 */
function get(object, path, defaultValue) {
  var result = object == null ? undefined : baseGet(object, path);
  return result === undefined ? defaultValue : result;
}

/**
 * The inverse of `_.toPairs`; this method returns an object composed
 * from key-value `pairs`.
 *
 * @static
 * @memberOf _
 * @since 4.0.0
 * @category Array
 * @param {Array} pairs The key-value pairs.
 * @returns {Object} Returns the new object.
 * @example
 *
 * _.fromPairs([['a', 1], ['b', 2]]);
 * // => { 'a': 1, 'b': 2 }
 */
function fromPairs(pairs) {
  var index = -1,
      length = pairs == null ? 0 : pairs.length,
      result = {};

  while (++index < length) {
    var pair = pairs[index];
    result[pair[0]] = pair[1];
  }
  return result;
}

const isBoolean = (val) => typeof val === "boolean";
const isNumber = (val) => typeof val === "number";
const isElement = (e) => {
  if (typeof Element === "undefined")
    return false;
  return e instanceof Element;
};
const isStringNumber = (val) => {
  if (!isString(val)) {
    return false;
  }
  return !Number.isNaN(Number(val));
};

function tryOnScopeDispose(fn) {
  if (getCurrentScope()) {
    onScopeDispose(fn);
    return true;
  }
  return false;
}
function toValue(r) {
  return typeof r === "function" ? r() : unref(r);
}
const isClient = typeof window !== "undefined" && typeof document !== "undefined";
typeof WorkerGlobalScope !== "undefined" && globalThis instanceof WorkerGlobalScope;
const toString = Object.prototype.toString;
const isObject = (val) => toString.call(val) === "[object Object]";
const noop = () => {
};
function useTimeoutFn(cb, interval, options = {}) {
  const {
    immediate = true
  } = options;
  const isPending = ref(false);
  let timer = null;
  function clear() {
    if (timer) {
      clearTimeout(timer);
      timer = null;
    }
  }
  function stop() {
    isPending.value = false;
    clear();
  }
  function start(...args) {
    clear();
    isPending.value = true;
    timer = setTimeout(() => {
      isPending.value = false;
      timer = null;
      cb(...args);
    }, toValue(interval));
  }
  if (immediate) {
    isPending.value = true;
    if (isClient)
      start();
  }
  tryOnScopeDispose(stop);
  return {
    isPending: readonly(isPending),
    start,
    stop
  };
}

function unrefElement(elRef) {
  var _a;
  const plain = toValue(elRef);
  return (_a = plain == null ? void 0 : plain.$el) != null ? _a : plain;
}
const defaultWindow = isClient ? window : void 0;
function useEventListener(...args) {
  let target;
  let events2;
  let listeners;
  let options;
  if (typeof args[0] === "string" || Array.isArray(args[0])) {
    [events2, listeners, options] = args;
    target = defaultWindow;
  } else {
    [target, events2, listeners, options] = args;
  }
  if (!target)
    return noop;
  if (!Array.isArray(events2))
    events2 = [events2];
  if (!Array.isArray(listeners))
    listeners = [listeners];
  const cleanups = [];
  const cleanup = () => {
    cleanups.forEach((fn) => fn());
    cleanups.length = 0;
  };
  const register = (el, event, listener, options2) => {
    el.addEventListener(event, listener, options2);
    return () => el.removeEventListener(event, listener, options2);
  };
  const stopWatch = watch(
    () => [unrefElement(target), toValue(options)],
    ([el, options2]) => {
      cleanup();
      if (!el)
        return;
      const optionsClone = isObject(options2) ? { ...options2 } : options2;
      cleanups.push(
        ...events2.flatMap((event) => {
          return listeners.map((listener) => register(el, event, listener, optionsClone));
        })
      );
    },
    { immediate: true, flush: "post" }
  );
  const stop = () => {
    stopWatch();
    cleanup();
  };
  tryOnScopeDispose(stop);
  return stop;
}
function useMounted() {
  const isMounted = ref(false);
  const instance = getCurrentInstance();
  if (instance) {
    onMounted(() => {
      isMounted.value = true;
    }, instance);
  }
  return isMounted;
}
function useSupported(callback) {
  const isMounted = useMounted();
  return computed(() => {
    isMounted.value;
    return Boolean(callback());
  });
}
function useResizeObserver(target, callback, options = {}) {
  const { window: window2 = defaultWindow, ...observerOptions } = options;
  let observer;
  const isSupported = useSupported(() => window2 && "ResizeObserver" in window2);
  const cleanup = () => {
    if (observer) {
      observer.disconnect();
      observer = void 0;
    }
  };
  const targets = computed(() => Array.isArray(target) ? target.map((el) => unrefElement(el)) : [unrefElement(target)]);
  const stopWatch = watch(
    targets,
    (els) => {
      cleanup();
      if (isSupported.value && window2) {
        observer = new ResizeObserver(callback);
        for (const _el of els)
          _el && observer.observe(_el, observerOptions);
      }
    },
    { immediate: true, flush: "post" }
  );
  const stop = () => {
    cleanup();
    stopWatch();
  };
  tryOnScopeDispose(stop);
  return {
    isSupported,
    stop
  };
}

const initial = {
  current: 0
};
const zIndex = ref(0);
const defaultInitialZIndex = 2e3;
const ZINDEX_INJECTION_KEY = Symbol("elZIndexContextKey");
const zIndexContextKey = Symbol("zIndexContextKey");
const useZIndex = (zIndexOverrides) => {
  const increasingInjection = getCurrentInstance() ? inject(ZINDEX_INJECTION_KEY, initial) : initial;
  const zIndexInjection = zIndexOverrides || (getCurrentInstance() ? inject(zIndexContextKey, void 0) : void 0);
  const initialZIndex = computed(() => {
    const zIndexFromInjection = unref(zIndexInjection);
    return isNumber(zIndexFromInjection) ? zIndexFromInjection : defaultInitialZIndex;
  });
  const currentZIndex = computed(() => initialZIndex.value + zIndex.value);
  const nextZIndex = () => {
    increasingInjection.current++;
    zIndex.value = increasingInjection.current;
    return currentZIndex.value;
  };
  if (!isClient && !inject(ZINDEX_INJECTION_KEY)) ;
  return {
    initialZIndex,
    currentZIndex,
    nextZIndex
  };
};

var English = {
  name: "en",
  el: {
    breadcrumb: {
      label: "Breadcrumb"
    },
    colorpicker: {
      confirm: "OK",
      clear: "Clear",
      defaultLabel: "color picker",
      description: "current color is {color}. press enter to select a new color.",
      alphaLabel: "pick alpha value",
      alphaDescription: "alpha {alpha}, current color is {color}",
      hueLabel: "pick hue value",
      hueDescription: "hue {hue}, current color is {color}",
      svLabel: "pick saturation and brightness value",
      svDescription: "saturation {saturation}, brightness {brightness}, current color is {color}",
      predefineDescription: "select {value} as the color"
    },
    datepicker: {
      now: "Now",
      today: "Today",
      cancel: "Cancel",
      clear: "Clear",
      confirm: "OK",
      dateTablePrompt: "Use the arrow keys and enter to select the day of the month",
      monthTablePrompt: "Use the arrow keys and enter to select the month",
      yearTablePrompt: "Use the arrow keys and enter to select the year",
      selectedDate: "Selected date",
      selectDate: "Select date",
      selectTime: "Select time",
      startDate: "Start Date",
      startTime: "Start Time",
      endDate: "End Date",
      endTime: "End Time",
      prevYear: "Previous Year",
      nextYear: "Next Year",
      prevMonth: "Previous Month",
      nextMonth: "Next Month",
      year: "",
      month1: "January",
      month2: "February",
      month3: "March",
      month4: "April",
      month5: "May",
      month6: "June",
      month7: "July",
      month8: "August",
      month9: "September",
      month10: "October",
      month11: "November",
      month12: "December",
      weeks: {
        sun: "Sun",
        mon: "Mon",
        tue: "Tue",
        wed: "Wed",
        thu: "Thu",
        fri: "Fri",
        sat: "Sat"
      },
      weeksFull: {
        sun: "Sunday",
        mon: "Monday",
        tue: "Tuesday",
        wed: "Wednesday",
        thu: "Thursday",
        fri: "Friday",
        sat: "Saturday"
      },
      months: {
        jan: "Jan",
        feb: "Feb",
        mar: "Mar",
        apr: "Apr",
        may: "May",
        jun: "Jun",
        jul: "Jul",
        aug: "Aug",
        sep: "Sep",
        oct: "Oct",
        nov: "Nov",
        dec: "Dec"
      }
    },
    inputNumber: {
      decrease: "decrease number",
      increase: "increase number"
    },
    select: {
      loading: "Loading",
      noMatch: "No matching data",
      noData: "No data",
      placeholder: "Select"
    },
    mention: {
      loading: "Loading"
    },
    dropdown: {
      toggleDropdown: "Toggle Dropdown"
    },
    cascader: {
      noMatch: "No matching data",
      loading: "Loading",
      placeholder: "Select",
      noData: "No data"
    },
    pagination: {
      goto: "Go to",
      pagesize: "/page",
      total: "Total {total}",
      pageClassifier: "",
      page: "Page",
      prev: "Go to previous page",
      next: "Go to next page",
      currentPage: "page {pager}",
      prevPages: "Previous {pager} pages",
      nextPages: "Next {pager} pages",
      deprecationWarning: "Deprecated usages detected, please refer to the el-pagination documentation for more details"
    },
    dialog: {
      close: "Close this dialog"
    },
    drawer: {
      close: "Close this dialog"
    },
    messagebox: {
      title: "Message",
      confirm: "OK",
      cancel: "Cancel",
      error: "Illegal input",
      close: "Close this dialog"
    },
    upload: {
      deleteTip: "press delete to remove",
      delete: "Delete",
      preview: "Preview",
      continue: "Continue"
    },
    slider: {
      defaultLabel: "slider between {min} and {max}",
      defaultRangeStartLabel: "pick start value",
      defaultRangeEndLabel: "pick end value"
    },
    table: {
      emptyText: "No Data",
      confirmFilter: "Confirm",
      resetFilter: "Reset",
      clearFilter: "All",
      sumText: "Sum",
      selectAllLabel: "Select all rows",
      selectRowLabel: "Select this row",
      expandRowLabel: "Expand this row",
      collapseRowLabel: "Collapse this row",
      sortLabel: "Sort by {column}",
      filterLabel: "Filter by {column}"
    },
    tag: {
      close: "Close this tag"
    },
    tour: {
      next: "Next",
      previous: "Previous",
      finish: "Finish",
      close: "Close this dialog"
    },
    tree: {
      emptyText: "No Data"
    },
    transfer: {
      noMatch: "No matching data",
      noData: "No data",
      titles: ["List 1", "List 2"],
      filterPlaceholder: "Enter keyword",
      noCheckedFormat: "{total} items",
      hasCheckedFormat: "{checked}/{total} checked"
    },
    image: {
      error: "FAILED"
    },
    pageHeader: {
      title: "Back"
    },
    popconfirm: {
      confirmButtonText: "Yes",
      cancelButtonText: "No"
    },
    carousel: {
      leftArrow: "Carousel arrow left",
      rightArrow: "Carousel arrow right",
      indicator: "Carousel switch to index {index}"
    }
  }
};

const buildTranslator = (locale) => (path, option) => translate(path, option, unref(locale));
const translate = (path, option, locale) => get(locale, path, path).replace(
  /\{(\w+)\}/g,
  (_, key) => {
    var _a;
    return `${(_a = option == null ? void 0 : option[key]) != null ? _a : `{${key}}`}`;
  }
);
const buildLocaleContext = (locale) => {
  const lang = computed(() => unref(locale).name);
  const localeRef = isRef(locale) ? locale : ref(locale);
  return {
    lang,
    locale: localeRef,
    t: buildTranslator(locale)
  };
};
const localeContextKey = Symbol("localeContextKey");
const useLocale = (localeOverrides) => {
  const locale = localeOverrides || inject(localeContextKey, ref());
  return buildLocaleContext(computed(() => locale.value || English));
};

const epPropKey = "__epPropKey";
const definePropType = (val) => val;
const isEpProp = (val) => isObject$2(val) && !!val[epPropKey];
const buildProp = (prop, key) => {
  if (!isObject$2(prop) || isEpProp(prop))
    return prop;
  const { values, required, default: defaultValue, type, validator } = prop;
  const _validator = values || validator ? (val) => {
    let valid = false;
    let allowedValues = [];
    if (values) {
      allowedValues = Array.from(values);
      if (hasOwn(prop, "default")) {
        allowedValues.push(defaultValue);
      }
      valid || (valid = allowedValues.includes(val));
    }
    if (validator)
      valid || (valid = validator(val));
    if (!valid && allowedValues.length > 0) {
      const allowValuesText = [...new Set(allowedValues)].map((value) => JSON.stringify(value)).join(", ");
      warn(
        `Invalid prop: validation failed${key ? ` for prop "${key}"` : ""}. Expected one of [${allowValuesText}], got value ${JSON.stringify(
          val
        )}.`
      );
    }
    return valid;
  } : void 0;
  const epProp = {
    type,
    required: !!required,
    validator: _validator,
    [epPropKey]: true
  };
  if (hasOwn(prop, "default"))
    epProp.default = defaultValue;
  return epProp;
};
const buildProps = (props) => fromPairs(
  Object.entries(props).map(([key, option]) => [
    key,
    buildProp(option, key)
  ])
);

const componentSizes = ["", "default", "small", "large"];

const useSizeProp = buildProp({
  type: String,
  values: componentSizes,
  required: false
});
const SIZE_INJECTION_KEY = Symbol("size");

const emptyValuesContextKey = Symbol("emptyValuesContextKey");
const useEmptyValuesProps = buildProps({
  emptyValues: Array,
  valueOnClear: {
    type: definePropType([
      String,
      Number,
      Boolean,
      Function
    ]),
    default: void 0,
    validator: (val) => {
      val = isFunction$1(val) ? val() : val;
      if (isArray$1(val)) {
        return val.every((item) => !item);
      }
      return !val;
    }
  }
});

const keysOf = (arr) => Object.keys(arr);

const globalConfig = ref();
function useGlobalConfig(key, defaultValue = void 0) {
  const config = getCurrentInstance() ? inject(configProviderContextKey, globalConfig) : globalConfig;
  {
    return config;
  }
}
function useGlobalComponentSettings(block, sizeFallback) {
  const config = useGlobalConfig();
  const ns = useNamespace(
    block,
    computed(() => {
      var _a;
      return ((_a = config.value) == null ? void 0 : _a.namespace) || defaultNamespace;
    })
  );
  const locale = useLocale(computed(() => {
    var _a;
    return (_a = config.value) == null ? void 0 : _a.locale;
  }));
  const zIndex = useZIndex(
    computed(() => {
      var _a;
      return ((_a = config.value) == null ? void 0 : _a.zIndex) || defaultInitialZIndex;
    })
  );
  const size = computed(() => {
    var _a;
    return unref(sizeFallback) || ((_a = config.value) == null ? void 0 : _a.size) || "";
  });
  provideGlobalConfig(computed(() => unref(config) || {}));
  return {
    ns,
    locale,
    zIndex,
    size
  };
}
const provideGlobalConfig = (config, app, global = false) => {
  var _a;
  const inSetup = !!getCurrentInstance();
  const oldConfig = inSetup ? useGlobalConfig() : void 0;
  const provideFn = (_a = void 0 ) != null ? _a : inSetup ? provide : void 0;
  if (!provideFn) {
    return;
  }
  const context = computed(() => {
    const cfg = unref(config);
    if (!(oldConfig == null ? void 0 : oldConfig.value))
      return cfg;
    return mergeConfig(oldConfig.value, cfg);
  });
  provideFn(configProviderContextKey, context);
  provideFn(
    localeContextKey,
    computed(() => context.value.locale)
  );
  provideFn(
    namespaceContextKey,
    computed(() => context.value.namespace)
  );
  provideFn(
    zIndexContextKey,
    computed(() => context.value.zIndex)
  );
  provideFn(SIZE_INJECTION_KEY, {
    size: computed(() => context.value.size || "")
  });
  provideFn(
    emptyValuesContextKey,
    computed(() => ({
      emptyValues: context.value.emptyValues,
      valueOnClear: context.value.valueOnClear
    }))
  );
  if (global || !globalConfig.value) {
    globalConfig.value = context.value;
  }
  return context;
};
const mergeConfig = (a, b) => {
  const keys = [.../* @__PURE__ */ new Set([...keysOf(a), ...keysOf(b)])];
  const obj = {};
  for (const key of keys) {
    obj[key] = b[key] !== void 0 ? b[key] : a[key];
  }
  return obj;
};

var _export_sfc$1 = (sfc, props) => {
  const target = sfc.__vccOpts || sfc;
  for (const [key, val] of props) {
    target[key] = val;
  }
  return target;
};

const withInstall = (main, extra) => {
  main.install = (app) => {
    for (const comp of [main, ...Object.values({})]) {
      app.component(comp.name, comp);
    }
  };
  return main;
};
const withInstallFunction = (fn, name) => {
  fn.install = (app) => {
    fn._context = app._context;
    app.config.globalProperties[name] = fn;
  };
  return fn;
};

function addUnit(value, defaultUnit = "px") {
  if (!value && value !== 0)
    return "";
  if (isNumber(value) || isStringNumber(value)) {
    return `${value}${defaultUnit}`;
  } else if (isString(value)) {
    return value;
  }
}

const iconProps = buildProps({
  size: {
    type: definePropType([Number, String])
  },
  color: {
    type: String
  }
});

const _sfc_main$3 = defineComponent({
  ...{
    name: "ElIcon",
    inheritAttrs: false
  },
  __name: "icon",
  props: iconProps,
  setup(__props) {
    const props = __props;
    const ns = useNamespace("icon");
    const style = computed(() => {
      const { size, color } = props;
      const fontSize = addUnit(size);
      if (!fontSize && !color)
        return {};
      return {
        fontSize,
        "--color": color
      };
    });
    return (_ctx, _cache) => {
      return openBlock(), createElementBlock(
        "i",
        mergeProps({
          class: unref(ns).b(),
          style: style.value
        }, _ctx.$attrs),
        [
          renderSlot(_ctx.$slots, "default")
        ],
        16
      );
    };
  }
});
var Icon = /* @__PURE__ */ _export_sfc$1(_sfc_main$3, [["__file", "/home/runner/work/element-plus/element-plus/packages/components/icon/src/icon.vue"]]);

const ElIcon = withInstall(Icon);

/*! Element Plus Icons Vue v2.3.2 */

var _sfc_main50 = /* @__PURE__ */ defineComponent({
  name: "CircleCloseFilled",
  __name: "circle-close-filled",
  setup(__props) {
    return (_ctx, _cache) => (openBlock(), createElementBlock("svg", {
      xmlns: "http://www.w3.org/2000/svg",
      viewBox: "0 0 1024 1024"
    }, [
      createElementVNode("path", {
        fill: "currentColor",
        d: "M512 64a448 448 0 1 1 0 896 448 448 0 0 1 0-896m0 393.664L407.936 353.6a38.4 38.4 0 1 0-54.336 54.336L457.664 512 353.6 616.064a38.4 38.4 0 1 0 54.336 54.336L512 566.336 616.064 670.4a38.4 38.4 0 1 0 54.336-54.336L566.336 512 670.4 407.936a38.4 38.4 0 1 0-54.336-54.336z"
      })
    ]));
  }
}), circle_close_filled_default = _sfc_main50;
var _sfc_main56 = /* @__PURE__ */ defineComponent({
  name: "Close",
  __name: "close",
  setup(__props) {
    return (_ctx, _cache) => (openBlock(), createElementBlock("svg", {
      xmlns: "http://www.w3.org/2000/svg",
      viewBox: "0 0 1024 1024"
    }, [
      createElementVNode("path", {
        fill: "currentColor",
        d: "M764.288 214.592 512 466.88 259.712 214.592a31.936 31.936 0 0 0-45.12 45.12L466.752 512 214.528 764.224a31.936 31.936 0 1 0 45.12 45.184L512 557.184l252.288 252.288a31.936 31.936 0 0 0 45.12-45.12L557.12 512.064l252.288-252.352a31.936 31.936 0 1 0-45.12-45.184z"
      })
    ]));
  }
}), close_default = _sfc_main56;
var _sfc_main143 = /* @__PURE__ */ defineComponent({
  name: "InfoFilled",
  __name: "info-filled",
  setup(__props) {
    return (_ctx, _cache) => (openBlock(), createElementBlock("svg", {
      xmlns: "http://www.w3.org/2000/svg",
      viewBox: "0 0 1024 1024"
    }, [
      createElementVNode("path", {
        fill: "currentColor",
        d: "M512 64a448 448 0 1 1 0 896.064A448 448 0 0 1 512 64m67.2 275.072c33.28 0 60.288-23.104 60.288-57.344s-27.072-57.344-60.288-57.344c-33.28 0-60.16 23.104-60.16 57.344s26.88 57.344 60.16 57.344M590.912 699.2c0-6.848 2.368-24.64 1.024-34.752l-52.608 60.544c-10.88 11.456-24.512 19.392-30.912 17.28a12.99 12.99 0 0 1-8.256-14.72l87.68-276.992c7.168-35.136-12.544-67.2-54.336-71.296-44.096 0-108.992 44.736-148.48 101.504 0 6.784-1.28 23.68.064 33.792l52.544-60.608c10.88-11.328 23.552-19.328 29.952-17.152a12.8 12.8 0 0 1 7.808 16.128L388.48 728.576c-10.048 32.256 8.96 63.872 55.04 71.04 67.84 0 107.904-43.648 147.456-100.416z"
      })
    ]));
  }
}), info_filled_default = _sfc_main143;
var _sfc_main249 = /* @__PURE__ */ defineComponent({
  name: "SuccessFilled",
  __name: "success-filled",
  setup(__props) {
    return (_ctx, _cache) => (openBlock(), createElementBlock("svg", {
      xmlns: "http://www.w3.org/2000/svg",
      viewBox: "0 0 1024 1024"
    }, [
      createElementVNode("path", {
        fill: "currentColor",
        d: "M512 64a448 448 0 1 1 0 896 448 448 0 0 1 0-896m-55.808 536.384-99.52-99.584a38.4 38.4 0 1 0-54.336 54.336l126.72 126.72a38.27 38.27 0 0 0 54.336 0l262.4-262.464a38.4 38.4 0 1 0-54.272-54.336z"
      })
    ]));
  }
}), success_filled_default = _sfc_main249;
var _sfc_main287 = /* @__PURE__ */ defineComponent({
  name: "WarningFilled",
  __name: "warning-filled",
  setup(__props) {
    return (_ctx, _cache) => (openBlock(), createElementBlock("svg", {
      xmlns: "http://www.w3.org/2000/svg",
      viewBox: "0 0 1024 1024"
    }, [
      createElementVNode("path", {
        fill: "currentColor",
        d: "M512 64a448 448 0 1 1 0 896 448 448 0 0 1 0-896m0 192a58.43 58.43 0 0 0-58.24 63.744l23.36 256.384a35.072 35.072 0 0 0 69.76 0l23.296-256.384A58.43 58.43 0 0 0 512 256m0 512a51.2 51.2 0 1 0 0-102.4 51.2 51.2 0 0 0 0 102.4"
      })
    ]));
  }
}), warning_filled_default = _sfc_main287;

const iconPropType = definePropType([
  String,
  Object,
  Function
]);
const TypeComponents = {
  Close: close_default};
const TypeComponentsMap = {
  primary: info_filled_default,
  success: success_filled_default,
  warning: warning_filled_default,
  error: circle_close_filled_default,
  info: info_filled_default
};

const isAndroid = () => isClient && /android/i.test(window.navigator.userAgent);

const mutable = (val) => val;

const EVENT_CODE = {
  tab: "Tab",
  enter: "Enter",
  space: "Space",
  left: "ArrowLeft",
  up: "ArrowUp",
  right: "ArrowRight",
  down: "ArrowDown",
  esc: "Escape",
  delete: "Delete",
  backspace: "Backspace",
  numpadEnter: "NumpadEnter",
  pageUp: "PageUp",
  pageDown: "PageDown",
  home: "Home",
  end: "End"
};

const getEventCode = (event) => {
  if (event.code && event.code !== "Unidentified")
    return event.code;
  const key = getEventKey(event);
  if (key) {
    if (Object.values(EVENT_CODE).includes(key))
      return key;
    switch (key) {
      case " ":
        return EVENT_CODE.space;
      default:
        return "";
    }
  }
  return "";
};
const getEventKey = (event) => {
  let key = event.key && event.key !== "Unidentified" ? event.key : "";
  if (!key && event.type === "keyup" && isAndroid()) {
    const target = event.target;
    key = target.value.charAt(target.selectionStart - 1);
  }
  return key;
};

const badgeProps = buildProps({
  value: {
    type: [String, Number],
    default: ""
  },
  max: {
    type: Number,
    default: 99
  },
  isDot: Boolean,
  hidden: Boolean,
  type: {
    type: String,
    values: ["primary", "success", "warning", "info", "danger"],
    default: "danger"
  },
  showZero: {
    type: Boolean,
    default: true
  },
  color: String,
  badgeStyle: {
    type: definePropType([String, Object, Array])
  },
  offset: {
    type: definePropType(Array),
    default: [0, 0]
  },
  badgeClass: {
    type: String
  }
});

const _sfc_main$2 = defineComponent({
  ...{
    name: "ElBadge"
  },
  __name: "badge",
  props: badgeProps,
  setup(__props, { expose: __expose }) {
    const props = __props;
    const ns = useNamespace("badge");
    const content = computed(() => {
      if (props.isDot)
        return "";
      if (isNumber(props.value) && isNumber(props.max)) {
        return props.max < props.value ? `${props.max}+` : `${props.value}`;
      }
      return `${props.value}`;
    });
    const style = computed(() => {
      var _a;
      return [
        {
          backgroundColor: props.color,
          marginRight: addUnit(-props.offset[0]),
          marginTop: addUnit(props.offset[1])
        },
        (_a = props.badgeStyle) != null ? _a : {}
      ];
    });
    __expose({
      content
    });
    return (_ctx, _cache) => {
      return openBlock(), createElementBlock(
        "div",
        {
          class: normalizeClass(unref(ns).b())
        },
        [
          renderSlot(_ctx.$slots, "default"),
          createVNode(Transition, {
            name: `${unref(ns).namespace.value}-zoom-in-center`,
            persisted: ""
          }, {
            default: withCtx(() => [
              withDirectives(createElementVNode(
                "sup",
                {
                  class: normalizeClass([
                    unref(ns).e("content"),
                    unref(ns).em("content", _ctx.type),
                    unref(ns).is("fixed", !!_ctx.$slots.default),
                    unref(ns).is("dot", _ctx.isDot),
                    unref(ns).is("hide-zero", !_ctx.showZero && _ctx.value === 0),
                    _ctx.badgeClass
                  ]),
                  style: normalizeStyle(style.value)
                },
                [
                  renderSlot(_ctx.$slots, "content", { value: content.value }, () => [
                    createTextVNode(
                      toDisplayString(content.value),
                      1
                    )
                  ])
                ],
                6
              ), [
                [vShow, !_ctx.hidden && (content.value || _ctx.isDot || _ctx.$slots.content)]
              ])
            ]),
            _: 3
          }, 8, ["name"])
        ],
        2
      );
    };
  }
});
var Badge = /* @__PURE__ */ _export_sfc$1(_sfc_main$2, [["__file", "/home/runner/work/element-plus/element-plus/packages/components/badge/src/badge.vue"]]);

const ElBadge = withInstall(Badge);

const configProviderProps = buildProps({
  a11y: {
    type: Boolean,
    default: true
  },
  locale: {
    type: definePropType(Object)
  },
  size: useSizeProp,
  button: {
    type: definePropType(Object)
  },
  card: {
    type: definePropType(Object)
  },
  dialog: {
    type: definePropType(Object)
  },
  link: {
    type: definePropType(Object)
  },
  experimentalFeatures: {
    type: definePropType(Object)
  },
  keyboardNavigation: {
    type: Boolean,
    default: true
  },
  message: {
    type: definePropType(Object)
  },
  zIndex: Number,
  namespace: {
    type: String,
    default: "el"
  },
  ...useEmptyValuesProps
});

const messageConfig = {
  placement: "top"
};
defineComponent({
  name: "ElConfigProvider",
  props: configProviderProps,
  setup(props, { slots }) {
    const config = provideGlobalConfig(props);
    watch(
      () => props.message,
      (val) => {
        var _a, _b;
        Object.assign(messageConfig, (_b = (_a = config == null ? void 0 : config.value) == null ? void 0 : _a.message) != null ? _b : {}, val != null ? val : {});
      },
      { immediate: true, deep: true }
    );
    return () => renderSlot(slots, "default", { config: config == null ? void 0 : config.value });
  }
});

const messageTypes = [
  "primary",
  "success",
  "info",
  "warning",
  "error"
];
const messagePlacement = [
  "top",
  "top-left",
  "top-right",
  "bottom",
  "bottom-left",
  "bottom-right"
];
const MESSAGE_DEFAULT_PLACEMENT = "top";
const messageDefaults = mutable({
  customClass: "",
  dangerouslyUseHTMLString: false,
  duration: 3e3,
  icon: void 0,
  id: "",
  message: "",
  onClose: void 0,
  showClose: false,
  type: "info",
  plain: false,
  offset: 16,
  placement: void 0,
  zIndex: 0,
  grouping: false,
  repeatNum: 1,
  appendTo: isClient ? document.body : void 0
});
const messageProps = buildProps({
  customClass: {
    type: String,
    default: messageDefaults.customClass
  },
  dangerouslyUseHTMLString: {
    type: Boolean,
    default: messageDefaults.dangerouslyUseHTMLString
  },
  duration: {
    type: Number,
    default: messageDefaults.duration
  },
  icon: {
    type: iconPropType,
    default: messageDefaults.icon
  },
  id: {
    type: String,
    default: messageDefaults.id
  },
  message: {
    type: definePropType([
      String,
      Object,
      Function
    ]),
    default: messageDefaults.message
  },
  onClose: {
    type: definePropType(Function),
    default: messageDefaults.onClose
  },
  showClose: {
    type: Boolean,
    default: messageDefaults.showClose
  },
  type: {
    type: String,
    values: messageTypes,
    default: messageDefaults.type
  },
  plain: {
    type: Boolean,
    default: messageDefaults.plain
  },
  offset: {
    type: Number,
    default: messageDefaults.offset
  },
  placement: {
    type: String,
    values: messagePlacement,
    default: messageDefaults.placement
  },
  zIndex: {
    type: Number,
    default: messageDefaults.zIndex
  },
  grouping: {
    type: Boolean,
    default: messageDefaults.grouping
  },
  repeatNum: {
    type: Number,
    default: messageDefaults.repeatNum
  }
});
const messageEmits = {
  destroy: () => true
};

const placementInstances = shallowReactive(
  {}
);
const getOrCreatePlacementInstances = (placement) => {
  if (!placementInstances[placement]) {
    placementInstances[placement] = shallowReactive([]);
  }
  return placementInstances[placement];
};
const getInstance = (id, placement) => {
  const instances = placementInstances[placement] || [];
  const idx = instances.findIndex((instance) => instance.id === id);
  const current = instances[idx];
  let prev;
  if (idx > 0) {
    prev = instances[idx - 1];
  }
  return { current, prev };
};
const getLastOffset = (id, placement) => {
  const { prev } = getInstance(id, placement);
  if (!prev)
    return 0;
  return prev.vm.exposed.bottom.value;
};
const getOffsetOrSpace = (id, offset, placement) => {
  const instances = placementInstances[placement] || [];
  const idx = instances.findIndex((instance) => instance.id === id);
  return idx > 0 ? 16 : offset;
};

const _hoisted_1$1 = ["id"];
const _hoisted_2$1 = ["innerHTML"];
const _sfc_main$1 = defineComponent({
  ...{
    name: "ElMessage"
  },
  __name: "message",
  props: messageProps,
  emits: messageEmits,
  setup(__props, { expose: __expose, emit: __emit }) {
    const { Close } = TypeComponents;
    const props = __props;
    const emit = __emit;
    const isStartTransition = ref(false);
    const { ns, zIndex } = useGlobalComponentSettings("message");
    const { currentZIndex, nextZIndex } = zIndex;
    const messageRef = ref();
    const visible = ref(false);
    const height = ref(0);
    let stopTimer = void 0;
    const badgeType = computed(
      () => props.type ? props.type === "error" ? "danger" : props.type : "info"
    );
    const typeClass = computed(() => {
      const type = props.type;
      return { [ns.bm("icon", type)]: type && TypeComponentsMap[type] };
    });
    const iconComponent = computed(
      () => props.icon || TypeComponentsMap[props.type] || ""
    );
    const placement = computed(() => props.placement || MESSAGE_DEFAULT_PLACEMENT);
    const lastOffset = computed(() => getLastOffset(props.id, placement.value));
    const offset = computed(() => {
      return getOffsetOrSpace(props.id, props.offset, placement.value) + lastOffset.value;
    });
    const bottom = computed(() => height.value + offset.value);
    const horizontalClass = computed(() => {
      if (placement.value.includes("left"))
        return ns.is("left");
      if (placement.value.includes("right"))
        return ns.is("right");
      return ns.is("center");
    });
    const verticalProperty = computed(
      () => placement.value.startsWith("top") ? "top" : "bottom"
    );
    const customStyle = computed(() => ({
      [verticalProperty.value]: `${offset.value}px`,
      zIndex: currentZIndex.value
    }));
    function startTimer() {
      if (props.duration === 0)
        return;
      ({ stop: stopTimer } = useTimeoutFn(() => {
        close();
      }, props.duration));
    }
    function clearTimer() {
      stopTimer == null ? void 0 : stopTimer();
    }
    function close() {
      visible.value = false;
      nextTick(() => {
        var _a;
        if (!isStartTransition.value) {
          (_a = props.onClose) == null ? void 0 : _a.call(props);
          emit("destroy");
        }
      });
    }
    function keydown(event) {
      const code = getEventCode(event);
      if (code === EVENT_CODE.esc) {
        close();
      }
    }
    onMounted(() => {
      startTimer();
      nextZIndex();
      visible.value = true;
    });
    watch(
      () => props.repeatNum,
      () => {
        clearTimer();
        startTimer();
      }
    );
    useEventListener(document, "keydown", keydown);
    useResizeObserver(messageRef, () => {
      height.value = messageRef.value.getBoundingClientRect().height;
    });
    __expose({
      visible,
      bottom,
      close
    });
    return (_ctx, _cache) => {
      return openBlock(), createBlock(Transition, {
        name: unref(ns).b("fade"),
        onBeforeEnter: _cache[0] || (_cache[0] = ($event) => isStartTransition.value = true),
        onBeforeLeave: _ctx.onClose,
        onAfterLeave: _cache[1] || (_cache[1] = ($event) => _ctx.$emit("destroy")),
        persisted: ""
      }, {
        default: withCtx(() => [
          withDirectives(createElementVNode("div", {
            id: _ctx.id,
            ref_key: "messageRef",
            ref: messageRef,
            class: normalizeClass([
              unref(ns).b(),
              { [unref(ns).m(_ctx.type)]: _ctx.type },
              unref(ns).is("closable", _ctx.showClose),
              unref(ns).is("plain", _ctx.plain),
              unref(ns).is("bottom", verticalProperty.value === "bottom"),
              horizontalClass.value,
              _ctx.customClass
            ]),
            style: normalizeStyle(customStyle.value),
            role: "alert",
            onMouseenter: clearTimer,
            onMouseleave: startTimer
          }, [
            _ctx.repeatNum > 1 ? (openBlock(), createBlock(unref(ElBadge), {
              key: 0,
              value: _ctx.repeatNum,
              type: badgeType.value,
              class: normalizeClass(unref(ns).e("badge"))
            }, null, 8, ["value", "type", "class"])) : createCommentVNode("v-if", true),
            iconComponent.value ? (openBlock(), createBlock(unref(ElIcon), {
              key: 1,
              class: normalizeClass([unref(ns).e("icon"), typeClass.value])
            }, {
              default: withCtx(() => [
                (openBlock(), createBlock(resolveDynamicComponent(iconComponent.value)))
              ]),
              _: 1
            }, 8, ["class"])) : createCommentVNode("v-if", true),
            renderSlot(_ctx.$slots, "default", {}, () => [
              !_ctx.dangerouslyUseHTMLString ? (openBlock(), createElementBlock(
                "p",
                {
                  key: 0,
                  class: normalizeClass(unref(ns).e("content"))
                },
                toDisplayString(_ctx.message),
                3
              )) : (openBlock(), createElementBlock(
                Fragment,
                { key: 1 },
                [
                  createCommentVNode(" Caution here, message could've been compromised, never use user's input as message "),
                  createElementVNode("p", {
                    class: normalizeClass(unref(ns).e("content")),
                    innerHTML: _ctx.message
                  }, null, 10, _hoisted_2$1)
                ],
                2112
              ))
            ]),
            _ctx.showClose ? (openBlock(), createBlock(unref(ElIcon), {
              key: 2,
              class: normalizeClass(unref(ns).e("closeBtn")),
              onClick: withModifiers(close, ["stop"])
            }, {
              default: withCtx(() => [
                createVNode(unref(Close))
              ]),
              _: 1
            }, 8, ["class"])) : createCommentVNode("v-if", true)
          ], 46, _hoisted_1$1), [
            [vShow, visible.value]
          ])
        ]),
        _: 3
      }, 8, ["name", "onBeforeLeave"]);
    };
  }
});
var MessageConstructor = /* @__PURE__ */ _export_sfc$1(_sfc_main$1, [["__file", "/home/runner/work/element-plus/element-plus/packages/components/message/src/message.vue"]]);

let seed = 1;
const normalizeAppendTo = (normalized) => {
  const appendTo = normalized.appendTo;
  if (!appendTo) {
    normalized.appendTo = document.body;
  } else if (isString(normalized.appendTo)) {
    let appendTo2 = document.querySelector(normalized.appendTo);
    if (!isElement(appendTo2)) {
      appendTo2 = document.body;
    }
    normalized.appendTo = appendTo2;
  }
};
const normalizePlacement = (normalized) => {
  if (!normalized.placement && isString(messageConfig.placement) && messageConfig.placement) {
    normalized.placement = messageConfig.placement;
  }
  if (!normalized.placement) {
    normalized.placement = MESSAGE_DEFAULT_PLACEMENT;
  }
  if (!messagePlacement.includes(normalized.placement)) {
    normalized.placement = MESSAGE_DEFAULT_PLACEMENT;
  }
};
const normalizeOptions = (params) => {
  const options = !params || isString(params) || isVNode(params) || isFunction$1(params) ? { message: params } : params;
  const normalized = {
    ...messageDefaults,
    ...options
  };
  normalizeAppendTo(normalized);
  normalizePlacement(normalized);
  if (isBoolean(messageConfig.grouping) && !normalized.grouping) {
    normalized.grouping = messageConfig.grouping;
  }
  if (isNumber(messageConfig.duration) && normalized.duration === 3e3) {
    normalized.duration = messageConfig.duration;
  }
  if (isNumber(messageConfig.offset) && normalized.offset === 16) {
    normalized.offset = messageConfig.offset;
  }
  if (isBoolean(messageConfig.showClose) && !normalized.showClose) {
    normalized.showClose = messageConfig.showClose;
  }
  if (isBoolean(messageConfig.plain) && !normalized.plain) {
    normalized.plain = messageConfig.plain;
  }
  return normalized;
};
const closeMessage = (instance) => {
  const placement = instance.props.placement || MESSAGE_DEFAULT_PLACEMENT;
  const instances = placementInstances[placement];
  const idx = instances.indexOf(instance);
  if (idx === -1)
    return;
  instances.splice(idx, 1);
  const { handler } = instance;
  handler.close();
};
const createMessage = ({ appendTo, ...options }, context) => {
  const id = `message_${seed++}`;
  const userOnClose = options.onClose;
  const container = document.createElement("div");
  const props = {
    ...options,
    id,
    onClose: () => {
      userOnClose == null ? void 0 : userOnClose();
      closeMessage(instance);
    },
    onDestroy: () => {
      render(null, container);
    }
  };
  const vnode = createVNode(
    MessageConstructor,
    props,
    isFunction$1(props.message) || isVNode(props.message) ? {
      default: isFunction$1(props.message) ? props.message : () => props.message
    } : null
  );
  vnode.appContext = context || message._context;
  render(vnode, container);
  appendTo.appendChild(container.firstElementChild);
  const vm = vnode.component;
  const handler = {
    close: () => {
      vm.exposed.close();
    }
  };
  const instance = {
    id,
    vnode,
    vm,
    handler,
    props: vnode.component.props
  };
  return instance;
};
const message = (options = {}, context) => {
  if (!isClient)
    return { close: () => void 0 };
  const normalized = normalizeOptions(options);
  const instances = getOrCreatePlacementInstances(
    normalized.placement || MESSAGE_DEFAULT_PLACEMENT
  );
  if (normalized.grouping && instances.length) {
    const instance2 = instances.find(
      ({ vnode: vm }) => {
        var _a;
        return ((_a = vm.props) == null ? void 0 : _a.message) === normalized.message;
      }
    );
    if (instance2) {
      instance2.props.repeatNum += 1;
      instance2.props.type = normalized.type;
      return instance2.handler;
    }
  }
  if (isNumber(messageConfig.max) && instances.length >= messageConfig.max) {
    return { close: () => void 0 };
  }
  const instance = createMessage(normalized, context);
  instances.push(instance);
  return instance.handler;
};
messageTypes.forEach((type) => {
  message[type] = (options = {}, appContext) => {
    const normalized = normalizeOptions(options);
    return message({ ...normalized, type }, appContext);
  };
});
function closeAll(type) {
  for (const placement in placementInstances) {
    if (hasOwn(placementInstances, placement)) {
      const instances = [...placementInstances[placement]];
      for (const instance of instances) {
        if (!type || type === instance.props.type) {
          instance.handler.close();
        }
      }
    }
  }
}
function closeAllByPlacement(placement) {
  if (!placementInstances[placement])
    return;
  const instances = [...placementInstances[placement]];
  instances.forEach((instance) => instance.handler.close());
}
message.closeAll = closeAll;
message.closeAllByPlacement = closeAllByPlacement;
message._context = null;

const ElMessage = withInstallFunction(message, "$message");

const _export_sfc = (sfc, props) => {
  const target = sfc.__vccOpts || sfc;
  for (const [key, val] of props) {
    target[key] = val;
  }
  return target;
};

const _hoisted_1 = { class: "financial-report-workbench" };
const _hoisted_2 = { class: "panel-container" };
const _hoisted_3 = { class: "nav-section" };
const _hoisted_4 = { class: "section-header" };
const _hoisted_5 = { class: "section-more" };
const _hoisted_6 = { class: "tree-node" };
const _hoisted_7 = { class: "filter-section" };
const _hoisted_8 = { class: "section-header" };
const _hoisted_9 = { class: "section-more" };
const _hoisted_10 = { class: "panel-container" };
const _hoisted_11 = { class: "kpi-cards" };
const _hoisted_12 = { class: "kpi-content" };
const _hoisted_13 = { class: "kpi-info" };
const _hoisted_14 = { class: "kpi-title" };
const _hoisted_15 = { class: "kpi-value" };
const _hoisted_16 = { class: "kpi-icon" };
const _hoisted_17 = { class: "chart-section" };
const _hoisted_18 = { class: "section-header" };
const _hoisted_19 = { class: "section-more" };
const _hoisted_20 = {
  key: 1,
  class: "chart-placeholder"
};
const _hoisted_21 = {
  key: 1,
  class: "chart-placeholder"
};
const _hoisted_22 = { class: "data-table-section" };
const _hoisted_23 = { class: "section-header" };
const _hoisted_24 = { class: "section-more" };
const _hoisted_25 = { class: "panel-container" };
const _hoisted_26 = { class: "action-section" };
const _hoisted_27 = { class: "action-buttons" };
const _hoisted_28 = { class: "detail-section" };
const _hoisted_29 = {
  key: 0,
  class: "detail-content"
};
const _hoisted_30 = { class: "detail-info" };
const _hoisted_31 = { class: "detail-item" };
const _hoisted_32 = { class: "detail-item" };
const _hoisted_33 = { class: "detail-item" };
const _hoisted_34 = { class: "detail-item" };
const _hoisted_35 = { class: "detail-item" };
const _hoisted_36 = { class: "comment-section" };
const _hoisted_37 = { class: "comment-list" };
const _hoisted_38 = { class: "comment-author" };
const _hoisted_39 = { class: "comment-text" };
const _hoisted_40 = { class: "comment-time" };
const _hoisted_41 = {
  key: 1,
  class: "no-data"
};
const _hoisted_42 = { class: "ai-dialog-header" };
const _hoisted_43 = { class: "ai-content" };
const _hoisted_44 = { class: "ai-input-box" };
const _hoisted_45 = { class: "ai-input-box" };
const _hoisted_46 = { class: "ai-footer" };

const _sfc_main = {
  __name: 'Page',
  setup(__props) {

const request = (window.__HC_REQUEST__ || function(){ return Promise.reject(new Error("request not injected")); }); // 假设项目中有统一的request封装
// const useUserStore = () => (window.__HC_STORES__ && window.__HC_STORES__["user"]) || {}; // 如需获取用户信息

// --- 状态定义 ---
const loading = reactive({
  global: false,
  charts: false,
  summary: false
});

// 筛选条件
const filters = reactive({
  period: ['2024-01', '2024-06'],
  company: '总公司',
  currency: 'CNY'
});

// 报表树（静态，如需要可动态获取）
const reportTree = ref([
  {
    id: 1,
    label: '利润表',
    icon: 'fas fa-chart-line',
    children: [
      { id: 11, label: '月度利润表', icon: 'fas fa-calendar-alt' },
      { id: 12, label: '季度利润表', icon: 'fas fa-chart-bar' }
    ]
  },
  {
    id: 2,
    label: '资产负债表',
    icon: 'fas fa-balance-scale',
    children: [
      { id: 21, label: '月度资产负债表', icon: 'fas fa-calendar-alt' },
      { id: 22, label: '年度资产负债表', icon: 'fas fa-chart-pie' }
    ]
  },
  {
    id: 3,
    label: '现金流量表',
    icon: 'fas fa-money-bill-wave',
    children: [
      { id: 31, label: '月度现金流量表', icon: 'fas fa-calendar-alt' },
      { id: 32, label: '季度现金流量表', icon: 'fas fa-chart-line' }
    ]
  }
]);

const treeProps = { children: 'children', label: 'label' };

// --- 动态数据 ---
const kpiData = ref([]); // 动态KPI数据
const summaryData = ref([]); // 动态摘要列表
const activeTab = ref('trend');
const chartsLoaded = ref({ trend: false, structure: false });
const trendChart = ref(null);
const structureChart = ref(null);
let trendChartInstance = null;
let structureChartInstance = null;

// 右侧批注与详情
const selectedData = ref(null);
const newComment = ref('');
const comments = ref([]); // 批注数据

// AI助手
const showAIPanel = ref(false);
const aiBackground = ref('');
const aiResult = ref('');

// --- 核心数据获取方法 (调用数据服务)---
const callDataService = async (code, params = {}) => {
  try {
    const res = await request({
      url: `/api/lc/data-service/${code}`,
      method: 'post',
      data: params
    });
    // 假设返回格式为 { code: 200, data: [...] }
    if (res.code === 200) {
      return res.data
    } else {
      ElMessage.error(res.msg || '数据加载失败');
      return []
    }
  } catch (error) {
    console.error(`服务 ${code} 调用失败:`, error);
    ElMessage.error('网络错误，请稍后重试');
    return []
  }
};

// 加载KPI指标
const loadKpiData = async () => {
  const params = {
    startMonth: filters.period?.[0],
    endMonth: filters.period?.[1],
    company: filters.company,
    currency: filters.currency
  };
  const data = await callDataService('api_lc_cwbb_kpi_overview', params);
  if (data && data.length) {
    // 映射后端字段到前端展示格式
    kpiData.value = data.map(item => ({
      title: item.kpi_name,
      value: `${item.currency_symbol || '¥'} ${item.current_value}`,
      trend: `${item.change_rate >= 0 ? '+' : ''}${item.change_rate}%`,
      trendType: item.change_rate >= 0 ? 'trend-up' : 'trend-down',
      trendIcon: item.change_rate >= 0 ? 'fas fa-arrow-up' : 'fas fa-arrow-down',
      icon: item.icon_class || 'fas fa-chart-line',
      gradient: item.gradient || 'linear-gradient(135deg, #667eea 0%, #764ba2 100%)'
    }));
  } else {
    // 默认空数据处理
    kpiData.value = [];
  }
};

// 加载摘要列表
const loadSummaryData = async () => {
  loading.summary = true;
  const params = {
    startMonth: filters.period?.[0],
    endMonth: filters.period?.[1],
    company: filters.company,
    currency: filters.currency
  };
  const data = await callDataService('api_lc_cwbb_list_key_items', params);
  if (data && data.length) {
    summaryData.value = data;
  } else {
    summaryData.value = [];
  }
  loading.summary = false;
};

// 加载趋势图数据
const loadTrendChartData = async () => {
  loading.charts = true;
  const params = {
    startMonth: filters.period?.[0],
    endMonth: filters.period?.[1],
    company: filters.company,
    currency: filters.currency,
    reportType: 'profit' // 假设趋势分析主要看利润表
  };
  const data = await callDataService('api_lc_cwbb_trend_monthly', params);
  if (data && data.length && trendChartInstance) {
    const months = data.map(item => item.month);
    const revenueData = data.map(item => item.revenue_amount);
    const profitData = data.map(item => item.profit_amount);
    trendChartInstance.setOption({
      xAxis: { data: months },
      series: [
        { name: '营业收入', data: revenueData },
        { name: '净利润', data: profitData }
      ]
    });
  }
  loading.charts = false;
};

// 加载结构图数据
const loadStructureChartData = async () => {
  loading.charts = true;
  const params = {
    startMonth: filters.period?.[0],
    endMonth: filters.period?.[1],
    company: filters.company,
    currency: filters.currency
  };
  const data = await callDataService('api_lc_cwbb_structure_cost', params);
  if (data && data.length && structureChartInstance) {
    const pieData = data.map(item => ({ name: item.category_name, value: item.amount }));
    structureChartInstance.setOption({
      series: [{ data: pieData }]
    });
  }
  loading.charts = false;
};

// --- 图表初始化与联动 ---
const initTrendChart = () => {
  if (trendChart.value) {
    trendChartInstance = echarts.init(trendChart.value);
    trendChartInstance.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: [] },
      yAxis: { type: 'value', name: '金额(万元)' },
      series: [
        { name: '营业收入', type: 'line', smooth: true },
        { name: '净利润', type: 'line', smooth: true }
      ]
    });
    trendChartInstance.on('click', (params) => {
      if (params.componentType === 'series') {
        ElMessage.info(`点击了${params.name}的数据点，支持下钻功能开发中`);
      }
    });
    loadTrendChartData();
  }
};

const initStructureChart = () => {
  if (structureChart.value) {
    structureChartInstance = echarts.init(structureChart.value);
    structureChartInstance.setOption({
      tooltip: { trigger: 'item' },
      legend: { top: 'bottom' },
      series: [{ name: '成本结构', type: 'pie', radius: '50%', data: [] }]
    });
    structureChartInstance.on('click', (params) => {
      ElMessage.info(`点击了${params.name}，支持下钻功能开发中`);
    });
    loadStructureChartData();
  }
};

// --- 页面交互逻辑 ---
const handleGenerate = async () => {
  loading.global = true;
  await refreshAllData();
  loading.global = false;
  ElMessage.success('报表生成成功');
};

const refreshAllData = async () => {
  await Promise.all([
    loadKpiData(),
    loadSummaryData(),
    // 如果当前图表已激活，刷新对应的图表数据
    activeTab.value === 'trend' && chartsLoaded.value.trend ? loadTrendChartData() : null,
    activeTab.value === 'structure' && chartsLoaded.value.structure ? loadStructureChartData() : null
  ]);
};

const refreshData = () => {
  refreshAllData();
  ElMessage.success('数据刷新成功');
};

const resetFilters = () => {
  filters.period = ['2024-01', '2024-06'];
  filters.company = '总公司';
  filters.currency = 'CNY';
  ElMessage.success('筛选条件已重置');
  handleGenerate(); // 重置后自动生成
};

const handleTabClick = (tab) => {
  if (tab.props.name === 'trend' && !chartsLoaded.value.trend) {
    nextTick(() => {
      initTrendChart();
      chartsLoaded.value.trend = true;
    });
  } else if (tab.props.name === 'structure' && !chartsLoaded.value.structure) {
    nextTick(() => {
      initStructureChart();
      chartsLoaded.value.structure = true;
    });
  } else {
    nextTick(() => {
      if (tab.props.name === 'trend' && trendChartInstance) {
        trendChartInstance.resize();
      } else if (tab.props.name === 'structure' && structureChartInstance) {
        structureChartInstance.resize();
      }
    });
  }
};

const refreshCharts = () => {
  if (activeTab.value === 'trend' && chartsLoaded.value.trend && trendChartInstance) {
    loadTrendChartData();
    trendChartInstance.resize();
  } else if (activeTab.value === 'structure' && chartsLoaded.value.structure && structureChartInstance) {
    loadStructureChartData();
    structureChartInstance.resize();
  }
};

const showDetail = (row) => {
  selectedData.value = row;
  // 加载该数据项的批注（模拟）
  loadCommentsForItem(row.id);
};

const loadCommentsForItem = async (itemId) => {
  // 调用批注数据服务
  const data = await callDataService('api_lc_cwbb_list_comments', { itemId });
  if (data && data.length) {
    comments.value = data;
  } else {
    comments.value = [];
  }
};

const addComment = async () => {
  if (!newComment.value.trim()) {
    ElMessage.warning('请输入批注内容');
    return
  }
  if (!selectedData.value) {
    ElMessage.warning('请先选择一个数据项');
    return
  }
  // 调用数据服务添加批注 (INSERT)
  const res = await request({
    url: '/lowCode/data/lc_cwbb_comment', // 假设有批注表
    method: 'post',
    data: {
      item_id: selectedData.value.id,
      comment_text: newComment.value,
      // 其他字段如创建人由后端自动获取
    }
  });
  if (res.code === 200) {
    ElMessage.success('批注添加成功');
    newComment.value = '';
    loadCommentsForItem(selectedData.value.id); // 刷新批注列表
  } else {
    ElMessage.error(res.msg || '添加失败');
  }
};

// --- 辅助与操作函数 ---
const formatMoney = (value) => {
  if (value === undefined || value === null) return '¥ 0万'
  return '¥ ' + (value / 10000).toFixed(2) + '万'
};

const handleNodeClick = (data) => {
  ElMessage.info('权限不足，请联系管理员提升权限');
};

const handleMoreClick = () => {
  ElMessage.info('权限不足，请联系管理员提升权限');
};

const exportTableData = () => {
  ElMessage.info('权限不足，请联系管理员提升权限');
};

const viewVoucher = () => {
  ElMessage.info('权限不足，请联系管理员提升权限');
};

const exportReport = (type) => {
  ElMessage.info(`导出${type.toUpperCase()}文件，权限不足，请联系管理员提升权限`);
};

const handlePrint = () => {
  ElMessage.info('权限不足，请联系管理员提升权限');
};

const handleSendEmail = () => {
  ElMessage.info('权限不足，请联系管理员提升权限');
};

const handleFavorite = () => {
  ElMessage.success('已添加到收藏');
};

// AI助手功能
const handleAIAction = (action) => {
  if (action === 'transfer') {
    // 模拟AI分析，实际可调用AI服务
    const summary = `当前财务报表显示：营业收入为${kpiData.value[0]?.value || '--'}，同比增长${kpiData.value[0]?.trend || '--'}；净利润为${kpiData.value[1]?.value || '--'}，同比增长${kpiData.value[1]?.trend || '--'}；现金流净额为${kpiData.value[2]?.value || '--'}，同比增长${kpiData.value[2]?.trend || '--'}。`;
    aiBackground.value = summary;
    aiResult.value = '建议：1. 加强现金流管理，控制投资支出；2. 关注毛利率提升空间；3. 优化成本结构，提高净利润率；4. 定期进行财务分析，及时调整经营策略。';
  } else if (action === 'copy') {
    navigator.clipboard.writeText(aiBackground.value);
    ElMessage.success('需求说明已复制到剪贴板');
  } else if (action === 'accept') {
    ElMessage.success('已接受AI处理结果');
    showAIPanel.value = false;
  }
};

// --- 生命周期 ---
onMounted(() => {
  // 初始加载所有数据
  loadKpiData();
  loadSummaryData();
  // 默认激活趋势图，但不立即初始化图表DOM，等待tab切换时再初始化
  if (activeTab.value === 'trend') {
    nextTick(() => {
      initTrendChart();
      chartsLoaded.value.trend = true;
    });
  }
});

return (_ctx, _cache) => {
  const _component_Helmet = resolveComponent("Helmet");
  const _component_el_button = resolveComponent("el-button");
  const _component_el_tree = resolveComponent("el-tree");
  const _component_el_date_picker = resolveComponent("el-date-picker");
  const _component_el_form_item = resolveComponent("el-form-item");
  const _component_el_option = resolveComponent("el-option");
  const _component_el_select = resolveComponent("el-select");
  const _component_el_form = resolveComponent("el-form");
  const _component_el_col = resolveComponent("el-col");
  const _component_el_tab_pane = resolveComponent("el-tab-pane");
  const _component_el_tabs = resolveComponent("el-tabs");
  const _component_el_table_column = resolveComponent("el-table-column");
  const _component_el_table = resolveComponent("el-table");
  const _component_el_input = resolveComponent("el-input");
  const _component_el_row = resolveComponent("el-row");
  const _component_el_dialog = resolveComponent("el-dialog");
  const _directive_loading = resolveDirective("loading");

  return (openBlock(), createElementBlock("div", _hoisted_1, [
    createCommentVNode(" 页面元信息 "),
    createVNode(_component_Helmet, null, {
      default: withCtx(() => [...(_cache[15] || (_cache[15] = [
        createElementVNode("title", null, "财务报表工作台 - 惠点点财务管理", -1 /* CACHED */),
        createElementVNode("meta", {
          name: "keywords",
          content: "财务报表,利润表,资产负债表,现金流量表,财务分析"
        }, null, -1 /* CACHED */),
        createElementVNode("meta", {
          name: "description",
          content: "惠点点财务管理系统的财务报表工作台，提供报表导航、数据可视化、关键指标分析等功能"
        }, null, -1 /* CACHED */)
      ]))]),
      _: 1 /* STABLE */
    }),
    createCommentVNode(" 左中右三栏布局 "),
    createVNode(_component_el_row, {
      gutter: 20,
      class: "workbench-layout"
    }, {
      default: withCtx(() => [
        createCommentVNode(" 左侧：报表导航与筛选区 "),
        createVNode(_component_el_col, {
          span: 5,
          class: "left-panel"
        }, {
          default: withCtx(() => [
            createElementVNode("div", _hoisted_2, [
              createCommentVNode(" 报表类型树形导航 "),
              createElementVNode("div", _hoisted_3, [
                createElementVNode("div", _hoisted_4, [
                  _cache[17] || (_cache[17] = createElementVNode("i", { class: "fas fa-chart-line section-icon" }, null, -1 /* CACHED */)),
                  _cache[18] || (_cache[18] = createElementVNode("span", { class: "section-title" }, "报表类型", -1 /* CACHED */)),
                  createElementVNode("div", _hoisted_5, [
                    createVNode(_component_el_button, {
                      type: "text",
                      onClick: handleMoreClick
                    }, {
                      default: withCtx(() => [...(_cache[16] || (_cache[16] = [
                        createTextVNode("更多", -1 /* CACHED */)
                      ]))]),
                      _: 1 /* STABLE */
                    })
                  ])
                ]),
                createVNode(_component_el_tree, {
                  data: reportTree.value,
                  props: treeProps,
                  "node-key": "id",
                  "default-expand-all": "",
                  "highlight-current": "",
                  onNodeClick: handleNodeClick,
                  class: "report-tree"
                }, {
                  default: withCtx(({ node, data }) => [
                    createElementVNode("span", _hoisted_6, [
                      createElementVNode("i", {
                        class: normalizeClass(data.icon)
                      }, null, 2 /* CLASS */),
                      createElementVNode("span", null, toDisplayString(node.label), 1 /* TEXT */)
                    ])
                  ]),
                  _: 1 /* STABLE */
                }, 8 /* PROPS */, ["data"])
              ]),
              createCommentVNode(" 动态筛选面板 "),
              createElementVNode("div", _hoisted_7, [
                createElementVNode("div", _hoisted_8, [
                  _cache[20] || (_cache[20] = createElementVNode("i", { class: "fas fa-filter section-icon" }, null, -1 /* CACHED */)),
                  _cache[21] || (_cache[21] = createElementVNode("span", { class: "section-title" }, "筛选条件", -1 /* CACHED */)),
                  createElementVNode("div", _hoisted_9, [
                    createVNode(_component_el_button, {
                      type: "text",
                      onClick: resetFilters
                    }, {
                      default: withCtx(() => [...(_cache[19] || (_cache[19] = [
                        createTextVNode("重置", -1 /* CACHED */)
                      ]))]),
                      _: 1 /* STABLE */
                    })
                  ])
                ]),
                createVNode(_component_el_form, {
                  model: filters,
                  "label-width": "80px",
                  size: "small"
                }, {
                  default: withCtx(() => [
                    createVNode(_component_el_form_item, { label: "会计期间" }, {
                      default: withCtx(() => [
                        createVNode(_component_el_date_picker, {
                          modelValue: filters.period,
                          "onUpdate:modelValue": _cache[0] || (_cache[0] = $event => ((filters.period) = $event)),
                          type: "monthrange",
                          "range-separator": "至",
                          "start-placeholder": "开始月份",
                          "end-placeholder": "结束月份",
                          "value-format": "YYYY-MM",
                          class: "full-width"
                        }, null, 8 /* PROPS */, ["modelValue"])
                      ]),
                      _: 1 /* STABLE */
                    }),
                    createVNode(_component_el_form_item, { label: "核算单位" }, {
                      default: withCtx(() => [
                        createVNode(_component_el_select, {
                          modelValue: filters.company,
                          "onUpdate:modelValue": _cache[1] || (_cache[1] = $event => ((filters.company) = $event)),
                          placeholder: "请选择核算单位",
                          class: "full-width"
                        }, {
                          default: withCtx(() => [
                            createVNode(_component_el_option, {
                              label: "总公司",
                              value: "总公司"
                            }),
                            createVNode(_component_el_option, {
                              label: "分公司A",
                              value: "分公司A"
                            }),
                            createVNode(_component_el_option, {
                              label: "分公司B",
                              value: "分公司B"
                            })
                          ]),
                          _: 1 /* STABLE */
                        }, 8 /* PROPS */, ["modelValue"])
                      ]),
                      _: 1 /* STABLE */
                    }),
                    createVNode(_component_el_form_item, { label: "币种" }, {
                      default: withCtx(() => [
                        createVNode(_component_el_select, {
                          modelValue: filters.currency,
                          "onUpdate:modelValue": _cache[2] || (_cache[2] = $event => ((filters.currency) = $event)),
                          placeholder: "请选择币种",
                          class: "full-width"
                        }, {
                          default: withCtx(() => [
                            createVNode(_component_el_option, {
                              label: "人民币",
                              value: "CNY"
                            }),
                            createVNode(_component_el_option, {
                              label: "美元",
                              value: "USD"
                            }),
                            createVNode(_component_el_option, {
                              label: "欧元",
                              value: "EUR"
                            })
                          ]),
                          _: 1 /* STABLE */
                        }, 8 /* PROPS */, ["modelValue"])
                      ]),
                      _: 1 /* STABLE */
                    }),
                    createVNode(_component_el_form_item, null, {
                      default: withCtx(() => [
                        createVNode(_component_el_button, {
                          type: "primary",
                          onClick: handleGenerate,
                          class: "full-width",
                          loading: loading.global
                        }, {
                          default: withCtx(() => [...(_cache[22] || (_cache[22] = [
                            createTextVNode("一键生成", -1 /* CACHED */)
                          ]))]),
                          _: 1 /* STABLE */
                        }, 8 /* PROPS */, ["loading"])
                      ]),
                      _: 1 /* STABLE */
                    })
                  ]),
                  _: 1 /* STABLE */
                }, 8 /* PROPS */, ["model"])
              ])
            ])
          ]),
          _: 1 /* STABLE */
        }),
        createCommentVNode(" 中间：核心数据可视化区 "),
        createVNode(_component_el_col, {
          span: 13,
          class: "middle-panel"
        }, {
          default: withCtx(() => [
            createElementVNode("div", _hoisted_10, [
              createCommentVNode(" 关键财务指标卡片 "),
              createElementVNode("div", _hoisted_11, [
                (openBlock(true), createElementBlock(Fragment, null, renderList(kpiData.value, (kpi, index) => {
                  return (openBlock(), createElementBlock("div", {
                    class: "kpi-card",
                    key: index,
                    style: normalizeStyle({ background: kpi.gradient })
                  }, [
                    createElementVNode("div", _hoisted_12, [
                      createElementVNode("div", _hoisted_13, [
                        createElementVNode("div", _hoisted_14, toDisplayString(kpi.title), 1 /* TEXT */),
                        createElementVNode("div", _hoisted_15, toDisplayString(kpi.value), 1 /* TEXT */),
                        createElementVNode("div", {
                          class: normalizeClass(["kpi-trend", kpi.trendType])
                        }, [
                          createElementVNode("i", {
                            class: normalizeClass(kpi.trendIcon)
                          }, null, 2 /* CLASS */),
                          createTextVNode(" " + toDisplayString(kpi.trend), 1 /* TEXT */)
                        ], 2 /* CLASS */)
                      ]),
                      createElementVNode("div", _hoisted_16, [
                        createElementVNode("i", {
                          class: normalizeClass(kpi.icon)
                        }, null, 2 /* CLASS */)
                      ])
                    ])
                  ], 4 /* STYLE */))
                }), 128 /* KEYED_FRAGMENT */))
              ]),
              createCommentVNode(" 图表展示区 "),
              createElementVNode("div", _hoisted_17, [
                createElementVNode("div", _hoisted_18, [
                  _cache[24] || (_cache[24] = createElementVNode("i", { class: "fas fa-chart-bar section-icon" }, null, -1 /* CACHED */)),
                  _cache[25] || (_cache[25] = createElementVNode("span", { class: "section-title" }, "数据可视化", -1 /* CACHED */)),
                  createElementVNode("div", _hoisted_19, [
                    createVNode(_component_el_button, {
                      type: "text",
                      onClick: refreshCharts
                    }, {
                      default: withCtx(() => [...(_cache[23] || (_cache[23] = [
                        createTextVNode("刷新", -1 /* CACHED */)
                      ]))]),
                      _: 1 /* STABLE */
                    })
                  ])
                ]),
                createVNode(_component_el_tabs, {
                  modelValue: activeTab.value,
                  "onUpdate:modelValue": _cache[3] || (_cache[3] = $event => ((activeTab).value = $event)),
                  onTabClick: handleTabClick,
                  class: "chart-tabs"
                }, {
                  default: withCtx(() => [
                    createVNode(_component_el_tab_pane, {
                      label: "趋势分析",
                      name: "trend"
                    }, {
                      default: withCtx(() => [
                        (chartsLoaded.value.trend)
                          ? withDirectives((openBlock(), createElementBlock("div", {
                              key: 0,
                              ref_key: "trendChart",
                              ref: trendChart,
                              class: "chart-container"
                            }, null, 512 /* NEED_PATCH */)), [
                              [_directive_loading, loading.charts]
                            ])
                          : (openBlock(), createElementBlock("div", _hoisted_20, "点击激活图表"))
                      ]),
                      _: 1 /* STABLE */
                    }),
                    createVNode(_component_el_tab_pane, {
                      label: "结构分析",
                      name: "structure"
                    }, {
                      default: withCtx(() => [
                        (chartsLoaded.value.structure)
                          ? withDirectives((openBlock(), createElementBlock("div", {
                              key: 0,
                              ref_key: "structureChart",
                              ref: structureChart,
                              class: "chart-container"
                            }, null, 512 /* NEED_PATCH */)), [
                              [_directive_loading, loading.charts]
                            ])
                          : (openBlock(), createElementBlock("div", _hoisted_21, "点击激活图表"))
                      ]),
                      _: 1 /* STABLE */
                    })
                  ]),
                  _: 1 /* STABLE */
                }, 8 /* PROPS */, ["modelValue"])
              ]),
              createCommentVNode(" 关键数据摘要列表 "),
              createElementVNode("div", _hoisted_22, [
                createElementVNode("div", _hoisted_23, [
                  _cache[27] || (_cache[27] = createElementVNode("i", { class: "fas fa-table section-icon" }, null, -1 /* CACHED */)),
                  _cache[28] || (_cache[28] = createElementVNode("span", { class: "section-title" }, "关键数据摘要", -1 /* CACHED */)),
                  createElementVNode("div", _hoisted_24, [
                    createVNode(_component_el_button, {
                      type: "text",
                      onClick: exportTableData
                    }, {
                      default: withCtx(() => [...(_cache[26] || (_cache[26] = [
                        createTextVNode("导出", -1 /* CACHED */)
                      ]))]),
                      _: 1 /* STABLE */
                    })
                  ])
                ]),
                withDirectives((openBlock(), createBlock(_component_el_table, {
                  data: summaryData.value,
                  border: "",
                  stripe: "",
                  size: "small",
                  "max-height": "300"
                }, {
                  default: withCtx(() => [
                    createVNode(_component_el_table_column, {
                      prop: "reportType",
                      label: "报表类型",
                      width: "120"
                    }),
                    createVNode(_component_el_table_column, {
                      prop: "itemName",
                      label: "行项目",
                      width: "150"
                    }),
                    createVNode(_component_el_table_column, {
                      prop: "currentAmount",
                      label: "本期金额",
                      width: "120"
                    }, {
                      default: withCtx(({ row }) => [
                        createTextVNode(toDisplayString(formatMoney(row.currentAmount)), 1 /* TEXT */)
                      ]),
                      _: 1 /* STABLE */
                    }),
                    createVNode(_component_el_table_column, {
                      prop: "previousAmount",
                      label: "上期金额",
                      width: "120"
                    }, {
                      default: withCtx(({ row }) => [
                        createTextVNode(toDisplayString(formatMoney(row.previousAmount)), 1 /* TEXT */)
                      ]),
                      _: 1 /* STABLE */
                    }),
                    createVNode(_component_el_table_column, {
                      prop: "changeRate",
                      label: "同比变化",
                      width: "100"
                    }, {
                      default: withCtx(({ row }) => [
                        createElementVNode("span", {
                          style: normalizeStyle({ color: row.changeRate >= 0 ? '#f56c6c' : '#67c23a' })
                        }, toDisplayString(row.changeRate >= 0 ? '+' : '') + toDisplayString(row.changeRate) + "% ", 5 /* TEXT, STYLE */)
                      ]),
                      _: 1 /* STABLE */
                    }),
                    createVNode(_component_el_table_column, {
                      label: "操作",
                      width: "80"
                    }, {
                      default: withCtx(({ row }) => [
                        createVNode(_component_el_button, {
                          type: "text",
                          size: "small",
                          onClick: $event => (showDetail(row))
                        }, {
                          default: withCtx(() => [...(_cache[29] || (_cache[29] = [
                            createTextVNode("详情", -1 /* CACHED */)
                          ]))]),
                          _: 1 /* STABLE */
                        }, 8 /* PROPS */, ["onClick"])
                      ]),
                      _: 1 /* STABLE */
                    })
                  ]),
                  _: 1 /* STABLE */
                }, 8 /* PROPS */, ["data"])), [
                  [_directive_loading, loading.summary]
                ])
              ])
            ])
          ]),
          _: 1 /* STABLE */
        }),
        createCommentVNode(" 右侧：操作与详情区 "),
        createVNode(_component_el_col, {
          span: 6,
          class: "right-panel"
        }, {
          default: withCtx(() => [
            createElementVNode("div", _hoisted_25, [
              createCommentVNode(" 常用操作面板 "),
              createElementVNode("div", _hoisted_26, [
                _cache[36] || (_cache[36] = createElementVNode("div", { class: "section-header" }, [
                  createElementVNode("i", { class: "fas fa-tools section-icon" }),
                  createElementVNode("span", { class: "section-title" }, "常用操作"),
                  createElementVNode("div", { class: "section-more" })
                ], -1 /* CACHED */)),
                createElementVNode("div", _hoisted_27, [
                  createVNode(_component_el_button, {
                    size: "small",
                    onClick: _cache[4] || (_cache[4] = $event => (exportReport('pdf')))
                  }, {
                    default: withCtx(() => [...(_cache[30] || (_cache[30] = [
                      createElementVNode("i", { class: "fas fa-file-pdf" }, null, -1 /* CACHED */),
                      createTextVNode(" PDF导出 ", -1 /* CACHED */)
                    ]))]),
                    _: 1 /* STABLE */
                  }),
                  createVNode(_component_el_button, {
                    size: "small",
                    onClick: _cache[5] || (_cache[5] = $event => (exportReport('excel')))
                  }, {
                    default: withCtx(() => [...(_cache[31] || (_cache[31] = [
                      createElementVNode("i", { class: "fas fa-file-excel" }, null, -1 /* CACHED */),
                      createTextVNode(" Excel导出 ", -1 /* CACHED */)
                    ]))]),
                    _: 1 /* STABLE */
                  }),
                  createVNode(_component_el_button, {
                    size: "small",
                    onClick: handlePrint
                  }, {
                    default: withCtx(() => [...(_cache[32] || (_cache[32] = [
                      createElementVNode("i", { class: "fas fa-print" }, null, -1 /* CACHED */),
                      createTextVNode(" 打印 ", -1 /* CACHED */)
                    ]))]),
                    _: 1 /* STABLE */
                  }),
                  createVNode(_component_el_button, {
                    size: "small",
                    onClick: handleSendEmail
                  }, {
                    default: withCtx(() => [...(_cache[33] || (_cache[33] = [
                      createElementVNode("i", { class: "fas fa-envelope" }, null, -1 /* CACHED */),
                      createTextVNode(" 发送邮件 ", -1 /* CACHED */)
                    ]))]),
                    _: 1 /* STABLE */
                  }),
                  createVNode(_component_el_button, {
                    size: "small",
                    onClick: refreshData,
                    loading: loading.global
                  }, {
                    default: withCtx(() => [...(_cache[34] || (_cache[34] = [
                      createElementVNode("i", { class: "fas fa-sync-alt" }, null, -1 /* CACHED */),
                      createTextVNode(" 刷新 ", -1 /* CACHED */)
                    ]))]),
                    _: 1 /* STABLE */
                  }, 8 /* PROPS */, ["loading"]),
                  createVNode(_component_el_button, {
                    size: "small",
                    onClick: handleFavorite
                  }, {
                    default: withCtx(() => [...(_cache[35] || (_cache[35] = [
                      createElementVNode("i", { class: "fas fa-star" }, null, -1 /* CACHED */),
                      createTextVNode(" 收藏 ", -1 /* CACHED */)
                    ]))]),
                    _: 1 /* STABLE */
                  })
                ])
              ]),
              createCommentVNode(" 数据详情与批注面板 "),
              createElementVNode("div", _hoisted_28, [
                _cache[44] || (_cache[44] = createElementVNode("div", { class: "section-header" }, [
                  createElementVNode("i", { class: "fas fa-info-circle section-icon" }),
                  createElementVNode("span", { class: "section-title" }, "数据详情与批注"),
                  createElementVNode("div", { class: "section-more" })
                ], -1 /* CACHED */)),
                (selectedData.value)
                  ? (openBlock(), createElementBlock("div", _hoisted_29, [
                      createElementVNode("div", _hoisted_30, [
                        createElementVNode("div", _hoisted_31, [
                          _cache[37] || (_cache[37] = createElementVNode("span", { class: "detail-label" }, "项目名称：", -1 /* CACHED */)),
                          createElementVNode("span", null, toDisplayString(selectedData.value.itemName), 1 /* TEXT */)
                        ]),
                        createElementVNode("div", _hoisted_32, [
                          _cache[38] || (_cache[38] = createElementVNode("span", { class: "detail-label" }, "报表类型：", -1 /* CACHED */)),
                          createElementVNode("span", null, toDisplayString(selectedData.value.reportType), 1 /* TEXT */)
                        ]),
                        createElementVNode("div", _hoisted_33, [
                          _cache[39] || (_cache[39] = createElementVNode("span", { class: "detail-label" }, "本期金额：", -1 /* CACHED */)),
                          createElementVNode("span", null, toDisplayString(formatMoney(selectedData.value.currentAmount)), 1 /* TEXT */)
                        ]),
                        createElementVNode("div", _hoisted_34, [
                          _cache[40] || (_cache[40] = createElementVNode("span", { class: "detail-label" }, "上期金额：", -1 /* CACHED */)),
                          createElementVNode("span", null, toDisplayString(formatMoney(selectedData.value.previousAmount)), 1 /* TEXT */)
                        ]),
                        createElementVNode("div", _hoisted_35, [
                          _cache[42] || (_cache[42] = createElementVNode("span", { class: "detail-label" }, "相关凭证：", -1 /* CACHED */)),
                          createVNode(_component_el_button, {
                            type: "text",
                            size: "small",
                            onClick: viewVoucher
                          }, {
                            default: withCtx(() => [...(_cache[41] || (_cache[41] = [
                              createTextVNode("查看凭证链接", -1 /* CACHED */)
                            ]))]),
                            _: 1 /* STABLE */
                          })
                        ])
                      ]),
                      createElementVNode("div", _hoisted_36, [
                        createVNode(_component_el_input, {
                          modelValue: newComment.value,
                          "onUpdate:modelValue": _cache[6] || (_cache[6] = $event => ((newComment).value = $event)),
                          type: "textarea",
                          rows: 3,
                          placeholder: "添加财务批注...",
                          size: "small"
                        }, null, 8 /* PROPS */, ["modelValue"]),
                        createVNode(_component_el_button, {
                          type: "primary",
                          size: "small",
                          onClick: addComment,
                          class: "comment-btn"
                        }, {
                          default: withCtx(() => [...(_cache[43] || (_cache[43] = [
                            createTextVNode("添加批注", -1 /* CACHED */)
                          ]))]),
                          _: 1 /* STABLE */
                        }),
                        createElementVNode("div", _hoisted_37, [
                          (openBlock(true), createElementBlock(Fragment, null, renderList(comments.value, (comment, idx) => {
                            return (openBlock(), createElementBlock("div", {
                              key: idx,
                              class: "comment-item"
                            }, [
                              createElementVNode("div", _hoisted_38, toDisplayString(comment.author), 1 /* TEXT */),
                              createElementVNode("div", _hoisted_39, toDisplayString(comment.text), 1 /* TEXT */),
                              createElementVNode("div", _hoisted_40, toDisplayString(comment.time), 1 /* TEXT */)
                            ]))
                          }), 128 /* KEYED_FRAGMENT */))
                        ])
                      ])
                    ]))
                  : (openBlock(), createElementBlock("div", _hoisted_41, "请点击表格中的\"详情\"查看数据明细"))
              ])
            ])
          ]),
          _: 1 /* STABLE */
        })
      ]),
      _: 1 /* STABLE */
    }),
    createCommentVNode(" AI助手浮动按钮 "),
    createElementVNode("div", {
      class: "ai-assistant-btn",
      onClick: _cache[7] || (_cache[7] = $event => (showAIPanel.value = true))
    }, [...(_cache[45] || (_cache[45] = [
      createElementVNode("i", { class: "fas fa-robot" }, null, -1 /* CACHED */),
      createTextVNode(" AI助手 ", -1 /* CACHED */)
    ]))]),
    createCommentVNode(" AI助手弹窗 "),
    createVNode(_component_el_dialog, {
      title: "AI助手",
      modelValue: showAIPanel.value,
      "onUpdate:modelValue": _cache[14] || (_cache[14] = $event => ((showAIPanel).value = $event)),
      width: "600px",
      "close-on-click-modal": false,
      class: "ai-dialog"
    }, {
      header: withCtx(() => [
        createElementVNode("div", _hoisted_42, [
          _cache[46] || (_cache[46] = createElementVNode("span", null, "AI助手", -1 /* CACHED */)),
          createElementVNode("i", {
            class: "el-icon-close",
            onClick: _cache[8] || (_cache[8] = $event => (showAIPanel.value = false)),
            style: {"cursor":"pointer"}
          })
        ])
      ]),
      footer: withCtx(() => [
        createElementVNode("div", _hoisted_46, [
          createVNode(_component_el_button, {
            onClick: _cache[11] || (_cache[11] = $event => (handleAIAction('transfer')))
          }, {
            default: withCtx(() => [...(_cache[49] || (_cache[49] = [
              createTextVNode("转交AI操作", -1 /* CACHED */)
            ]))]),
            _: 1 /* STABLE */
          }),
          createVNode(_component_el_button, {
            onClick: _cache[12] || (_cache[12] = $event => (handleAIAction('copy')))
          }, {
            default: withCtx(() => [...(_cache[50] || (_cache[50] = [
              createTextVNode("复制需求说明", -1 /* CACHED */)
            ]))]),
            _: 1 /* STABLE */
          }),
          createVNode(_component_el_button, {
            type: "primary",
            onClick: _cache[13] || (_cache[13] = $event => (handleAIAction('accept')))
          }, {
            default: withCtx(() => [...(_cache[51] || (_cache[51] = [
              createTextVNode("接受处理结果", -1 /* CACHED */)
            ]))]),
            _: 1 /* STABLE */
          })
        ])
      ]),
      default: withCtx(() => [
        createElementVNode("div", _hoisted_43, [
          createElementVNode("div", _hoisted_44, [
            _cache[47] || (_cache[47] = createElementVNode("div", { class: "ai-label" }, "背景和需求", -1 /* CACHED */)),
            createVNode(_component_el_input, {
              type: "textarea",
              modelValue: aiBackground.value,
              "onUpdate:modelValue": _cache[9] || (_cache[9] = $event => ((aiBackground).value = $event)),
              rows: 6,
              placeholder: "当前模拟数据的总结概括"
            }, null, 8 /* PROPS */, ["modelValue"])
          ]),
          createElementVNode("div", _hoisted_45, [
            _cache[48] || (_cache[48] = createElementVNode("div", { class: "ai-label" }, "AI处理结果", -1 /* CACHED */)),
            createVNode(_component_el_input, {
              type: "textarea",
              modelValue: aiResult.value,
              "onUpdate:modelValue": _cache[10] || (_cache[10] = $event => ((aiResult).value = $event)),
              rows: 6,
              placeholder: "AI将根据背景需求提供建议",
              readonly: ""
            }, null, 8 /* PROPS */, ["modelValue"])
          ])
        ])
      ]),
      _: 1 /* STABLE */
    }, 8 /* PROPS */, ["modelValue"])
  ]))
}
}

};
const Page = /*#__PURE__*/_export_sfc(_sfc_main, [['__scopeId',"data-v-ef5f6e20"]]);

export { Page, Page as default };
